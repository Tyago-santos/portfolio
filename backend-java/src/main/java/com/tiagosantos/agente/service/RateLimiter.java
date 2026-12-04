package com.tiagosantos.agente.service;

import com.tiagosantos.agente.config.AgenteProperties;
import com.tiagosantos.agente.exception.RateLimitException;
import org.springframework.stereotype.Component;

import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Rate limit simples em memória, por IP, em janela fixa. Suficiente para um
 * portfólio: protege a cota da Gemini sem exigir Redis.
 */
@Component
public class RateLimiter {

    private final ConcurrentHashMap<String, Window> windows = new ConcurrentHashMap<>();
    private final AtomicLong checks = new AtomicLong();
    private final long windowNanos;
    private final int maxRequests;

    public RateLimiter(AgenteProperties properties) {
        this.windowNanos = Math.max(1L, properties.getRateLimitWindowMs()) * 1_000_000L;
        this.maxRequests = Math.max(1, properties.getRateLimitMaxRequests());
    }

    /**
     * Conta uma requisição para a chave informada.
     *
     * @throws RateLimitException quando o limite da janela foi excedido.
     */
    public void check(String key) {
        String bucket = (key == null || key.isBlank()) ? "desconhecido" : key;
        long now = System.nanoTime();
        Window window = windows.computeIfAbsent(bucket, ignored -> new Window(now));

        long retryAfterSeconds;
        synchronized (window) {
            if (now - window.startNanos >= windowNanos) {
                window.startNanos = now;
                window.count = 0;
            }
            window.count += 1;

            if (window.count <= maxRequests) {
                cleanupIfNeeded(now);
                return;
            }

            long remainingNanos = windowNanos - (now - window.startNanos);
            retryAfterSeconds = Math.max(1L, (remainingNanos + 999_999_999L) / 1_000_000_000L);
        }

        throw new RateLimitException(retryAfterSeconds);
    }

    /** Remove janelas antigas de tempos em tempos para a memória não crescer. */
    private void cleanupIfNeeded(long now) {
        if (checks.incrementAndGet() % 1000 != 0) {
            return;
        }
        windows.entrySet().removeIf(entry -> now - entry.getValue().startNanos >= windowNanos);
    }

    private static final class Window {
        private long startNanos;
        private int count;

        private Window(long startNanos) {
            this.startNanos = startNanos;
        }
    }
}
