package com.tiagosantos.agente.service;

import java.util.List;

/**
 * Resumo de um repositório público do GitHub.
 */
public record GitHubRepository(
        String name,
        String description,
        String url,
        String language,
        List<String> topics,
        int stars,
        String updatedAt
) {
}
