package com.tiagosantos.agente.service;

import com.tiagosantos.agente.config.AgenteProperties;
import com.tiagosantos.agente.exception.RateLimitException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RateLimiterTest {

    private AgenteProperties properties(int max, long windowMs) {
        AgenteProperties properties = new AgenteProperties();
        properties.setRateLimitMaxRequests(max);
        properties.setRateLimitWindowMs(windowMs);
        return properties;
    }

    @Test
    void permiteAteOLimiteEDepoisBloqueia() {
        RateLimiter limiter = new RateLimiter(properties(2, 60_000));

        assertDoesNotThrow(() -> limiter.check("1.2.3.4"));
        assertDoesNotThrow(() -> limiter.check("1.2.3.4"));

        RateLimitException error = assertThrows(RateLimitException.class, () -> limiter.check("1.2.3.4"));
        assertTrue(error.getRetryAfterSeconds() >= 1);
    }

    @Test
    void isolaOContadorPorIp() {
        RateLimiter limiter = new RateLimiter(properties(1, 60_000));

        limiter.check("1.1.1.1");
        assertThrows(RateLimitException.class, () -> limiter.check("1.1.1.1"));
        assertDoesNotThrow(() -> limiter.check("2.2.2.2"));
    }

    @Test
    void liberaNovamenteDepoisDaJanela() throws InterruptedException {
        RateLimiter limiter = new RateLimiter(properties(1, 80));

        limiter.check("ip");
        assertThrows(RateLimitException.class, () -> limiter.check("ip"));

        Thread.sleep(140);
        assertDoesNotThrow(() -> limiter.check("ip"));
    }
}
