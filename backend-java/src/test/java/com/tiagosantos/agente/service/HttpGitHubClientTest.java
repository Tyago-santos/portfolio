package com.tiagosantos.agente.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import com.tiagosantos.agente.config.AgenteProperties;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.assertj.core.api.Assertions.assertThat;

class HttpGitHubClientTest {

    private static final String REPOSITORIES_JSON = """
            [
              {
                "name": "ia_study",
                "description": "Plataforma de estudos com IA",
                "html_url": "https://github.com/Tyago-santos/ia_study",
                "language": "TypeScript",
                "topics": ["ai", "study"],
                "stargazers_count": 3,
                "pushed_at": "2026-01-01T00:00:00Z",
                "fork": false
              },
              {
                "name": "fork-repo",
                "description": "Repositório forkado",
                "html_url": "https://github.com/Tyago-santos/fork-repo",
                "language": "JavaScript",
                "topics": [],
                "stargazers_count": 0,
                "pushed_at": "2025-01-01T00:00:00Z",
                "fork": true
              }
            ]
            """;

    private static final String README = "# Gnosis IA\nPlataforma de estudos com IA que gera resumos.";

    private HttpServer server;
    private ExecutorService serverExecutor;
    private final List<String> paths = Collections.synchronizedList(new ArrayList<>());
    private final List<String> authorizations = Collections.synchronizedList(new ArrayList<>());
    private volatile int repositoriesStatus = 200;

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
        paths.add(path);
        authorizations.add(exchange.getRequestHeaders().getFirst("Authorization"));

        int status = 200;
        String contentType = "application/json";
        String body;

        if (path.startsWith("/users/")) {
            status = repositoriesStatus;
            body = REPOSITORIES_JSON;
        } else if (path.endsWith("/readme")) {
            contentType = "text/plain";
            body = README;
        } else {
            status = 404;
            body = "{\"message\":\"Not Found\"}";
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
        properties.setGithubUser("Tyago-santos");
        properties.setGithubToken("ghp_test");
        properties.setGithubApiBaseUrl("http://127.0.0.1:" + server.getAddress().getPort());
        properties.setGithubTimeoutSeconds(5);
        properties.setGithubCacheTtlSeconds(600);
        properties.setGithubReadmeCacheTtlSeconds(600);
        properties.setGithubMaxReadmeChars(4000);
        properties.setGithubMaxMentions(2);
        return properties;
    }

    private HttpGitHubClient client(AgenteProperties properties) {
        return new HttpGitHubClient(properties, new ObjectMapper());
    }

    @Test
    void montaIndiceEReadmeDosRepositoriosCitados() {
        HttpGitHubClient client = client(properties());

        String context = client.contextFor("Me fale sobre o ia_study");

        assertThat(context)
                .contains("REPOSITÓRIOS DO GITHUB")
                .contains("ia_study: Plataforma de estudos com IA (TypeScript)")
                .contains("README DE ia_study")
                .contains("Plataforma de estudos com IA que gera resumos")
                .doesNotContain("fork-repo");
        assertThat(paths).containsExactly(
                "/users/Tyago-santos/repos",
                "/repos/Tyago-santos/ia_study/readme"
        );
        assertThat(authorizations).containsOnly("Bearer ghp_test");
    }

    @Test
    void usaCacheParaNaoEstourarOLimiteDoGitHub() {
        HttpGitHubClient client = client(properties());

        client.contextFor("Fale sobre o ia_study");
        client.contextFor("Fale de novo sobre o ia_study");

        assertThat(paths).hasSize(2);
    }

    @Test
    void semRepositorioCitadoNaoBaixaReadme() {
        HttpGitHubClient client = client(properties());

        String context = client.contextFor("Quais tecnologias ele domina?");

        assertThat(context).contains("ia_study").doesNotContain("README DE");
        assertThat(paths).hasSize(1);
    }

    @Test
    void falhaDoGitHubNaoQuebraOAgente() {
        repositoriesStatus = 500;
        HttpGitHubClient client = client(properties());

        assertThat(client.contextFor("Fale sobre o ia_study")).isEmpty();
    }
}
