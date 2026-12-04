package com.tiagosantos.agente.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * Carrega a base de conhecimento (Markdown) do classpath. Os arquivos vivem
 * apenas no servidor e nunca são servidos por HTTP.
 */
@Service
public class KnowledgeService {

    private static final List<String> FILES = List.of(
            "profile.md",
            "projects.md",
            "skills.md",
            "experience.md"
    );

    private final String knowledge;

    public KnowledgeService() {
        this.knowledge = load();
    }

    /** Contexto único com toda a base curada. */
    public String knowledge() {
        return knowledge;
    }

    private String load() {
        StringBuilder builder = new StringBuilder();

        for (String file : FILES) {
            ClassPathResource resource = new ClassPathResource("knowledge/" + file);
            try (InputStream input = resource.getInputStream()) {
                String content = new String(input.readAllBytes(), StandardCharsets.UTF_8).trim();
                if (!builder.isEmpty()) {
                    builder.append("\n\n");
                }
                builder.append("### ").append(file, 0, file.length() - ".md".length());
                builder.append('\n').append(content);
            } catch (IOException error) {
                throw new IllegalStateException("Não foi possível carregar a base de conhecimento: " + file, error);
            }
        }

        return builder.toString();
    }
}
