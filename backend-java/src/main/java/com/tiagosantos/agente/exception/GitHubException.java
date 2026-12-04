package com.tiagosantos.agente.exception;

/**
 * Falha ao consultar a API do GitHub. É tratada de forma silenciosa: o agente
 * segue respondendo com a base curada.
 */
public class GitHubException extends RuntimeException {

    public GitHubException(String message) {
        super(message);
    }

    public GitHubException(String message, Throwable cause) {
        super(message, cause);
    }
}
