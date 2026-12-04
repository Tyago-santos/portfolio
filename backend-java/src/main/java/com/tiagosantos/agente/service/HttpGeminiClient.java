package com.tiagosantos.agente.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.tiagosantos.agente.config.AgenteProperties;
import com.tiagosantos.agente.dto.ChatTurn;
import com.tiagosantos.agente.exception.GeminiException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Cliente da Gemini API via REST (sem SDK), com rotação de chaves quando uma
 * delas atinge a cota diária e suporte a streaming por SSE.
 */
@Component
public class HttpGeminiClient implements GeminiClient {

    private static final Logger log = LoggerFactory.getLogger(HttpGeminiClient.class);
    private static final int ERROR_BODY_LIMIT = 512;

    private final AgenteProperties properties;
    private final ObjectMapper mapper;
    private final KnowledgeService knowledge;
    private final SystemPrompt systemPrompt;
    private final GitHubClient githubClient;
    private final HttpClient http;
    private final AtomicInteger rotation = new AtomicInteger();

    public HttpGeminiClient(
            AgenteProperties properties,
            ObjectMapper mapper,
            KnowledgeService knowledge,
            SystemPrompt systemPrompt,
            GitHubClient githubClient
    ) {
        this.properties = properties;
        this.mapper = mapper;
        this.knowledge = knowledge;
        this.systemPrompt = systemPrompt;
        this.githubClient = githubClient;

        int timeoutSeconds = Math.max(1, properties.getGeminiTimeoutSeconds());
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(timeoutSeconds, 15)))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    @Override
    public boolean isConfigured() {
        return !resolveKeys().isEmpty();
    }

    @Override
    public String generateReply(String message, List<ChatTurn> history) {
        List<String> keys = requireKeys();
        String payload = buildPayload(message, history);
        int start = Math.floorMod(rotation.get(), keys.size());
        GeminiException quotaError = null;

        for (int offset = 0; offset < keys.size(); offset += 1) {
            int index = (start + offset) % keys.size();

            HttpResponse<String> response;
            try {
                response = send(keys.get(index), "generateContent", payload,
                        HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            } catch (IOException error) {
                throw new GeminiException("Falha de comunicação com a Gemini API", error);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new GeminiException("Chamada à Gemini API interrompida", error);
            }

            if (response.statusCode() == 200) {
                String text = extractText(response.body()).trim();
                if (text.isEmpty()) {
                    throw new GeminiException("A Gemini API retornou uma resposta vazia");
                }
                rotation.set((index + 1) % keys.size());
                return text;
            }

            GeminiException error = new GeminiException("Gemini API respondeu HTTP " + response.statusCode());
            if (isQuotaError(response.statusCode(), response.body())) {
                quotaError = error;
                log.warn("Cota da Gemini esgotada para a chave {}; tentando a próxima", index + 1);
                continue;
            }
            log.warn("Gemini API recusou a requisição (HTTP {}): {}", response.statusCode(), abbreviate(response.body()));
            throw error;
        }

        throw quotaError != null ? quotaError : new GeminiException("Nenhuma chave Gemini disponível");
    }

    @Override
    public void streamReply(String message, List<ChatTurn> history, Consumer<String> onDelta) {
        List<String> keys = requireKeys();
        String payload = buildPayload(message, history);
        int start = Math.floorMod(rotation.get(), keys.size());
        GeminiException quotaError = null;

        for (int offset = 0; offset < keys.size(); offset += 1) {
            int index = (start + offset) % keys.size();
            AtomicBoolean emitted = new AtomicBoolean(false);

            HttpResponse<InputStream> response;
            try {
                response = send(keys.get(index), "streamGenerateContent", payload,
                        HttpResponse.BodyHandlers.ofInputStream());
            } catch (IOException error) {
                throw new GeminiException("Falha de comunicação com a Gemini API", error);
            } catch (InterruptedException error) {
                Thread.currentThread().interrupt();
                throw new GeminiException("Chamada à Gemini API interrompida", error);
            }

            if (response.statusCode() != 200) {
                String body = readLimited(response.body());
                if (isQuotaError(response.statusCode(), body)) {
                    quotaError = new GeminiException("Gemini API respondeu HTTP " + response.statusCode());
                    log.warn("Cota da Gemini esgotada para a chave {}; tentando a próxima", index + 1);
                    continue;
                }
                log.warn("Gemini API recusou o stream (HTTP {}): {}", response.statusCode(), abbreviate(body));
                throw new GeminiException("Gemini API respondeu HTTP " + response.statusCode());
            }

            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(response.body(), StandardCharsets.UTF_8))) {

                String line;
                while ((line = reader.readLine()) != null) {
                    if (!line.startsWith("data:")) {
                        continue;
                    }
                    String data = line.substring(5).trim();
                    if (data.isEmpty() || "[DONE]".equals(data)) {
                        continue;
                    }

                    String delta = extractText(data);
                    if (!delta.isEmpty()) {
                        emitted.set(true);
                        onDelta.accept(delta);
                    }
                }
            } catch (IOException error) {
                throw new GeminiException("Falha ao ler o stream da Gemini API", error);
            }

            if (!emitted.get()) {
                throw new GeminiException("A Gemini API retornou uma resposta vazia");
            }

            rotation.set((index + 1) % keys.size());
            return;
        }

        throw quotaError != null ? quotaError : new GeminiException("Nenhuma chave Gemini disponível");
    }

    private <T> HttpResponse<T> send(
            String apiKey,
            String operation,
            String payload,
            HttpResponse.BodyHandler<T> handler
    ) throws IOException, InterruptedException {
        boolean stream = operation.startsWith("stream");
        String baseUrl = properties.getGeminiApiBaseUrl().replaceAll("/+$", "");
        String url = baseUrl + "/models/" + properties.getGeminiModel() + ":" + operation
                + (stream ? "?alt=sse" : "");

        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(Math.max(1, properties.getGeminiTimeoutSeconds())))
                .header("Content-Type", "application/json; charset=utf-8")
                .header("x-goog-api-key", apiKey)
                .header("Accept", stream ? "text/event-stream" : "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(payload, StandardCharsets.UTF_8))
                .build();

        return http.send(request, handler);
    }

    private String buildPayload(String message, List<ChatTurn> history) {
        ObjectNode root = mapper.createObjectNode();

        ObjectNode instruction = root.putObject("systemInstruction");
        instruction.putArray("parts")
                .addObject()
                .put("text", systemPrompt.build(knowledge.knowledge(), githubClient.contextFor(message)));

        ArrayNode contents = root.putArray("contents");
        if (history != null) {
            for (ChatTurn turn : history) {
                appendTurn(contents, turn.role(), turn.content());
            }
        }
        appendTurn(contents, "user", message);

        ObjectNode generation = root.putObject("generationConfig");
        generation.put("temperature", properties.getGeminiTemperature());
        generation.put("maxOutputTokens", properties.getGeminiMaxOutputTokens());

        try {
            return mapper.writeValueAsString(root);
        } catch (JsonProcessingException error) {
            throw new GeminiException("Não foi possível montar a requisição da Gemini", error);
        }
    }

    private void appendTurn(ArrayNode contents, String role, String content) {
        String safeRole = "model".equals(role) ? "model" : "user";
        ObjectNode turn = contents.addObject();
        turn.put("role", safeRole);
        turn.putArray("parts").addObject().put("text", content == null ? "" : content);
    }

    /** Extrai o texto de candidates[0].content.parts[*].text. */
    private String extractText(String json) {
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode candidates = root.path("candidates");
            if (!candidates.isArray() || candidates.isEmpty()) {
                return "";
            }

            JsonNode parts = candidates.get(0).path("content").path("parts");
            if (!parts.isArray()) {
                return "";
            }

            StringBuilder text = new StringBuilder();
            for (JsonNode part : parts) {
                JsonNode value = part.get("text");
                if (value != null && value.isTextual()) {
                    text.append(value.asText());
                }
            }
            return text.toString();
        } catch (JsonProcessingException error) {
            throw new GeminiException("A Gemini API retornou um JSON inválido", error);
        }
    }

    private List<String> requireKeys() {
        List<String> keys = resolveKeys();
        if (keys.isEmpty()) {
            throw new GeminiException("O assistente não está configurado: GEMINI_API_KEY ausente");
        }
        return keys;
    }

    /** Chaves principais + fallbacks, aceitando vírgula ou espaço como separador. */
    private List<String> resolveKeys() {
        return Stream.concat(
                        safeList(properties.getGeminiApiKeys()).stream(),
                        safeList(properties.getGeminiFallbackKeys()).stream()
                )
                .filter(Objects::nonNull)
                .flatMap(value -> Arrays.stream(value.split("[,\\s]+")))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .distinct()
                .toList();
    }

    private List<String> safeList(List<String> values) {
        return values == null ? List.of() : values;
    }

    private boolean isQuotaError(int status, String body) {
        if (status == 429) {
            return true;
        }
        String lower = body == null ? "" : body.toLowerCase();
        return lower.contains("resource_exhausted") || lower.contains("quota");
    }

    private String readLimited(InputStream input) {
        try (InputStream stream = input) {
            byte[] buffer = new byte[ERROR_BODY_LIMIT];
            int read = stream.read(buffer);
            return read <= 0 ? "" : new String(buffer, 0, read, StandardCharsets.UTF_8);
        } catch (IOException error) {
            return "";
        }
    }

    private String abbreviate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= ERROR_BODY_LIMIT ? value : value.substring(0, ERROR_BODY_LIMIT) + "…";
    }
}
