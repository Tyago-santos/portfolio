package com.tiagosantos.agente.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Uma fala do histórico. {@code role} aceita apenas "user" ou "model",
 * os mesmos papéis usados pela Gemini API.
 */
public record ChatTurn(
        @NotBlank(message = "Papel da mensagem não pode ficar vazio")
        @Pattern(regexp = "user|model", message = "Papel da mensagem inválido")
        String role,

        @NotBlank(message = "Conteúdo da mensagem não pode ficar vazio")
        @Size(max = 4000, message = "Conteúdo da mensagem muito longo")
        String content
) {
}
