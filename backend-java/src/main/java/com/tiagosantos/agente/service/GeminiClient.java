package com.tiagosantos.agente.service;

import com.tiagosantos.agente.dto.ChatTurn;

import java.util.List;
import java.util.function.Consumer;

/**
 * Abstração do provedor de IA. Permite trocar a implementação (ou usar um
 * dublê nos testes) sem acoplar o controller à Gemini.
 */
public interface GeminiClient {

    /** Indica se há pelo menos uma chave configurada. */
    boolean isConfigured();

    /** Resposta completa (sem streaming). */
    String generateReply(String message, List<ChatTurn> history);

    /**
     * Resposta em pedaços. Cada pedaço é entregue a {@code onDelta} na ordem
     * em que chega da API.
     */
    void streamReply(String message, List<ChatTurn> history, Consumer<String> onDelta);
}
