package com.tiagosantos.agente.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.tiagosantos.agente.config.AgenteProperties;
import com.tiagosantos.agente.dto.ChatTurn;
import com.tiagosantos.agente.exception.GeminiException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class HttpGeminiClientTest {

    private static final String GENERATE_BODY =
            "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Resposta de teste\"}]}}]}";

    private static final String STREAM_BODY =
            "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"Olá\"}]}}]}\n\n"
                    + "data: {\"candidates\":[{\"content\":{\"parts\":[{\"text\":\" mundo\"}]}}]}\n\n";

    private HttpServer server;
    private ExecutorService serverExecutor;
    private final List<String> keysSeen = Collections.synchronizedList(new ArrayList<>());
    private final List<String> bodiesSeen = Collections.synchronizedList(new ArrayList<>());
    private final AtomicReference<String> lastPath = new AtomicReference<>();
    private final AtomicReference<String> lastQuery = new AtomicReference<>();
    private volatile boolean quotaFirst;
    private volatile String generateBody = GENERATE_BODY;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serverExecutor = Executors.newCachedThreadPool();
        server.setExecutor(serverExecutor);
        server.createContext("/", this::handle);
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
        serverExecutor.shutdownNow();
    }

    private void handle(HttpExchange exchange) throws IOException {
        String path = exchange.getRequestURI().getPath();
        lastPath.set(path);
        lastQuery.set(exchange.getRequestURI().getQuery());
        keysSeen.add(exchange.getRequestHeaders().getFirst("x-goog-api-key"));
        bodiesSeen.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));

        boolean stream = path.contains(":streamGenerateContent");
        int status = 200;
        String contentType = "application/json";
        String body = generateBody;

        if (quotaFirst && keysSeen.size() == 1) {
            status = 429;
            body = "{\"error\":{\"code\":429,\"status\":\"RESOURCE_EXHAUSTED\"}}";
        } else if (stream) {
            contentType = "text/event-stream";
            body = STREAM_BODY;
        }

        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", contentType);
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream output = exchange.getResponseBody()) {
            output.write(bytes);
        }
    }

    private AgenteProperties properties() {
        AgenteProperties properties = new AgenteProperties();
        properties.setGeminiApiKeys(List.of("key-primary"));
        properties.setGeminiFallbackKeys(List.of("key-fallback"));
        properties.setGeminiModel("test-model");
        properties.setGeminiApiBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/v1beta");
        properties.setGeminiTimeoutSeconds(5);
        return properties;
    }

    private HttpGeminiClient client(AgenteProperties properties) {
        return client(properties, message -> "");
    }

    private HttpGeminiClient client(AgenteProperties properties, GitHubClient githubClient) {
        return new HttpGeminiClient(
                properties,
                new ObjectMapper(),
                new KnowledgeService(),
                new SystemPrompt(),
                githubClient
        );
    }

    @Test
    void geraRespostaComBaseDeConhecimentoEChaveNoCabecalho() {
        HttpGeminiClient client = client(properties());

        String reply = client.generateReply("Quem é Tiago?", List.of(new ChatTurn("user", "Oi")));

        assertThat(reply).isEqualTo("Resposta de teste");
        assertThat(keysSeen).containsExactly("key-primary");
        assertThat(lastPath.get()).isEqualTo("/v1beta/models/test-model:generateContent");
        assertThat(lastQuery.get()).isNull();
        assertThat(bodiesSeen.get(0))
                .contains("systemInstruction")
                .contains("Gnosis IA")
                .contains("Quem é Tiago?")
                .contains("\"role\":\"user\"")
                .contains("\"temperature\":0.5");
    }

    @Test
    void trocaDeChaveQuandoACotaEstoura() {
        quotaFirst = true;
        HttpGeminiClient client = client(properties());

        String reply = client.generateReply("Oi", List.of());

        assertThat(reply).isEqualTo("Resposta de teste");
        assertThat(keysSeen).containsExactly("key-primary", "key-fallback");
    }

    @Test
    void semChaveFalhaComErroControlado() {
        AgenteProperties properties = properties();
        properties.setGeminiApiKeys(List.of());
        properties.setGeminiFallbackKeys(List.of());

        assertThatThrownBy(() -> client(properties).generateReply("Oi", List.of()))
                .isInstanceOf(GeminiException.class);
    }

    @Test
    void respostaVaziaViraErroControlado() {
        generateBody = "{\"candidates\":[]}";

        assertThatThrownBy(() -> client(properties()).generateReply("Oi", List.of()))
                .isInstanceOf(GeminiException.class);
    }

    @Test
    void transmiteOsPedacosDoStreamNaOrdem() {
        List<String> deltas = new ArrayList<>();
        HttpGeminiClient client = client(properties());

        client.streamReply("Oi", List.of(), deltas::add);

        assertThat(deltas).containsExactly("Olá", " mundo");
        assertThat(lastPath.get()).isEqualTo("/v1beta/models/test-model:streamGenerateContent");
        assertThat(lastQuery.get()).isEqualTo("alt=sse");
        assertThat(bodiesSeen.get(0)).contains("\"text\":\"Oi\"");
    }

    @Test
    void anexaOContextoDoGitHubNaInstrucao() {
        HttpGeminiClient client = client(
                properties(),
                message -> "# REPOSITÓRIOS DO GITHUB (perfil público)\n- ia_study: plataforma de estudos"
        );

        client.generateReply("Fale sobre o ia_study", List.of());

        assertThat(bodiesSeen.get(0))
                .contains("CONTEXTO AO VIVO DO GITHUB")
                .contains("ia_study: plataforma de estudos");
    }
}
