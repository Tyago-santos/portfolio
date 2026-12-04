package com.tiagosantos.agente.exception;

/**
 * Falha ao falar com a Gemini API. A mensagem é interna e nunca deve ser
 * devolvida ao visitante.
 */
public class GeminiException extends RuntimeException {

    public GeminiException(String message) {
        super(message);
    }

    public GeminiException(String message, Throwable cause) {
        super(message, cause);
    }
}
