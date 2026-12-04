package com.tiagosantos.agente.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Executor dedicado às respostas em streaming (SSE). Threads daemon para não
 * impedirem o encerramento da aplicação.
 */
@Configuration
public class AsyncConfig {

    @Bean(name = "agenteExecutor", destroyMethod = "shutdown")
    public ExecutorService agenteExecutor() {
        AtomicInteger counter = new AtomicInteger();
        return Executors.newFixedThreadPool(4, runnable -> {
            Thread thread = new Thread(runnable, "agente-sse-" + counter.incrementAndGet());
            thread.setDaemon(true);
            return thread;
        });
    }
}
