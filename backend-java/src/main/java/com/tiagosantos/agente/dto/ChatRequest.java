package com.tiagosantos.agente.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.List;

/**
 * Corpo do POST /api/chat e /api/chat/stream.
 */
public record ChatRequest(
        @NotBlank(message = "Mensagem não pode ficar vazia")
        @Size(max = 2000, message = "Mensagem muito longa")
        String message,

        @Size(max = 10, message = "Histórico muito longo")
        List<@Valid ChatTurn> history
) {
    public ChatRequest {
        if (history == null) {
            history = List.of();
        }
    }
}
