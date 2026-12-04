package com.tiagosantos.agente.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tiagosantos.agente.config.AgenteProperties;
import com.tiagosantos.agente.dto.ChatRequest;
import com.tiagosantos.agente.dto.ChatResponse;
import com.tiagosantos.agente.dto.ChatTurn;
import com.tiagosantos.agente.dto.SuggestionsResponse;
import com.tiagosantos.agente.exception.GeminiException;
import com.tiagosantos.agente.service.GeminiClient;
import com.tiagosantos.agente.service.RateLimiter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executor;

/**
 * API do agente: saúde, sugestões, resposta completa e resposta em streaming.
 */
@RestController
@RequestMapping("/api")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private static final List<String> SUGGESTIONS = List.of(
            "Quem é Tiago Santos?",
            "Quais projetos ele já desenvolveu?",
            "Quais tecnologias ele domina?",
            "Qual a experiência dele com IA?",
            "Como entro em contato com ele?"
    );

    private static final String FRIENDLY_ERROR =
            "Não foi possível responder agora. Tente novamente em instantes.";

    private final GeminiClient gemini;
    private final RateLimiter rateLimiter;
    private final ObjectMapper mapper;
    private final Executor executor;
    private final long streamTimeoutMs;

    public ChatController(
            GeminiClient gemini,
            RateLimiter rateLimiter,
            ObjectMapper mapper,
            @Qualifier("agenteExecutor") Executor executor,
            AgenteProperties properties
    ) {
        this.gemini = gemini;
        this.rateLimiter = rateLimiter;
        this.mapper = mapper;
        this.executor = executor;
        this.streamTimeoutMs = Math.max(1, properties.getGeminiTimeoutSeconds()) * 1000L + 30_000L;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @GetMapping("/suggestions")
    public SuggestionsResponse suggestions() {
        return new SuggestionsResponse(SUGGESTIONS);
    }

    @PostMapping("/chat")
    public ChatResponse chat(@Valid @RequestBody ChatRequest request, HttpServletRequest http) {
        rateLimiter.check(clientIp(http));
        return new ChatResponse(gemini.generateReply(request.message(), request.history()));
    }

    @PostMapping(value = "/chat/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chatStream(@Valid @RequestBody ChatRequest request, HttpServletRequest http) {
        rateLimiter.check(clientIp(http));
        if (!gemini.isConfigured()) {
            throw new GeminiException("O assistente não está configurado");
        }

        SseEmitter emitter = new SseEmitter(streamTimeoutMs);
        emitter.onTimeout(emitter::complete);
        emitter.onError(error -> log.debug("Conexão SSE encerrada: {}", error.getMessage()));

        List<ChatTurn> history = List.copyOf(request.history());
        executor.execute(() -> runStream(request.message(), history, emitter));
        return emitter;
    }

    private void runStream(String message, List<ChatTurn> history, SseEmitter emitter) {
        try {
            gemini.streamReply(message, history, delta -> send(emitter, Map.of("delta", delta)));
            send(emitter, Map.of("done", true));
            emitter.complete();
        } catch (UncheckedIOException disconnected) {
            // O visitante fechou a aba ou a rede caiu: nada a fazer.
            emitter.complete();
        } catch (Exception error) {
            log.warn("Erro no stream do agente: {}", error.getMessage());
            try {
                send(emitter, Map.of("error", FRIENDLY_ERROR));
                emitter.complete();
            } catch (UncheckedIOException | IllegalStateException ignored) {
                emitter.complete();
            }
        }
    }

    private void send(SseEmitter emitter, Object payload) {
        try {
            emitter.send(SseEmitter.event().data(mapper.writeValueAsString(payload)));
        } catch (JsonProcessingException error) {
            throw new IllegalStateException("Não foi possível serializar o evento SSE", error);
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    private String clientIp(HttpServletRequest request) {
        return Optional.ofNullable(request.getHeader("X-Forwarded-For"))
                .map(value -> value.split(",")[0].trim())
                .filter(value -> !value.isEmpty())
                .orElseGet(request::getRemoteAddr);
    }
}
