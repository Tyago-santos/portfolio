package com.tiagosantos.agente.service;

/**
 * Contexto do GitHub anexado à instrução do sistema. A implementação deve
 * falhar de forma silenciosa (retornar string vazia) para o agente continuar
 * funcionando apenas com a base curada.
 */
public interface GitHubClient {

    String contextFor(String message);
}
