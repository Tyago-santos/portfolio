package com.tiagosantos.agente.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class KnowledgeServiceTest {

    @Test
    void carregaTodaABaseCurada() {
        String knowledge = new KnowledgeService().knowledge();

        assertThat(knowledge)
                .contains("### profile")
                .contains("### projects")
                .contains("### skills")
                .contains("### experience")
                .contains("Tiago Santos")
                .contains("Gnosis IA")
                .contains("Vittal Web")
                .contains("Java 17, Spring Boot")
                .contains("Agente do portfólio");
    }
}
