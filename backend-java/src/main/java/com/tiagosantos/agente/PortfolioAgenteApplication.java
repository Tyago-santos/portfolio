package com.tiagosantos.agente;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Ponto de entrada do agente de IA do portfólio.
 *
 * <p>Expõe uma API REST (JSON e SSE) que conversa com a Gemini API usando uma
 * base de conhecimento em Markdown sobre o Tiago. A chave da API fica apenas
 * no servidor.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class PortfolioAgenteApplication {

    public static void main(String[] args) {
        SpringApplication.run(PortfolioAgenteApplication.class, args);
    }
}
