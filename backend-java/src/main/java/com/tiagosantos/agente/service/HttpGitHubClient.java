package com.tiagosantos.agente.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tiagosantos.agente.config.AgenteProperties;
import com.tiagosantos.agente.exception.GitHubException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.regex.Pattern;

/**
 * Integração com o GitHub: lista os repositórios públicos do perfil e baixa o
 * README dos repositórios citados na pergunta. Tudo com cache em memória para
 * respeitar o limite da API (60 req/h sem token).
 */
@Component
public class HttpGitHubClient implements GitHubClient {

    private static final Logger log = LoggerFactory.getLogger(HttpGitHubClient.class);
    private static final Pattern REPO_NAME = Pattern.compile("^[A-Za-z0-9._-]+$");
    private static final String GITHUB_JSON = "application/vnd.github+json";
    private static final String GITHUB_RAW = "application/vnd.github.raw+json";

    private final AgenteProperties properties;
    private final ObjectMapper mapper;
    private final HttpClient http;
    private final long listTtlNanos;
    private final long readmeTtlNanos;

    private volatile Cache<List<GitHubRepository>> listCache;
    private final ConcurrentHashMap<String, Cache<String>> readmeCache = new ConcurrentHashMap<>();
    private final AtomicLong calls = new AtomicLong();

    public HttpGitHubClient(AgenteProperties properties, ObjectMapper mapper) {
        this.properties = properties;
        this.mapper = mapper;
        int timeout = Math.max(1, properties.getGithubTimeoutSeconds());
        this.http = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(Math.min(timeout, 10)))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
        this.listTtlNanos = Math.max(0, properties.getGithubCacheTtlSeconds()) * 1_000_000_000L;
        this.readmeTtlNanos = Math.max(0, properties.getGithubReadmeCacheTtlSeconds()) * 1_000_000_000L;
    }

    @Override
    public String contextFor(String message) {
        String user = trim(properties.getGithubUser());
        if (user.isEmpty()) {
            return "";
        }

        List<GitHubRepository> repositories;
        try {
            repositories = listRepositories();
        } catch (GitHubException error) {
            log.warn("GitHub indisponível; usando apenas a base curada: {}", error.getMessage());
            return "";
        }

        if (repositories.isEmpty()) {
            return "";
        }

        StringBuilder context = new StringBuilder("# REPOSITÓRIOS DO GITHUB (perfil público)\n");
        for (GitHubRepository repository : repositories) {
            context.append("- ").append(repository.name());
            if (!repository.description().isBlank()) {
                context.append(": ").append(repository.description());
            }
            if (!repository.language().isBlank()) {
                context.append(" (").append(repository.language()).append(')');
            }
            if (!repository.url().isBlank()) {
                context.append(" — ").append(repository.url());
            }
            context.append('\n');
        }

        for (String name : detectMentionedRepositories(message, repositories)) {
            try {
                String readme = getReadme(name);
                if (!readme.isBlank()) {
                    context.append("\n# README DE ").append(name).append(" (extraído do GitHub)\n")
                            .append(readme);
                }
            } catch (GitHubException error) {
                log.warn("Não foi possível ler o README de {}: {}", name, error.getMessage());
            }
        }

        return context.toString();
    }

    /** Lista os repositórios do perfil (sem forks), com cache. */
    List<GitHubRepository> listRepositories() {
        Cache<List<GitHubRepository>> cached = listCache;
        long now = System.nanoTime();
        if (cached != null && now - cached.loadedAtNanos() < listTtlNanos) {
            return cached.value();
        }

        HttpResponse<String> response = send(
                "/users/" + trim(properties.getGithubUser()) + "/repos?per_page=100&sort=updated&type=owner",
                GITHUB_JSON,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );

        if (response.statusCode() != 200) {
            throw new GitHubException("GitHub API respondeu HTTP " + response.statusCode());
        }

        List<GitHubRepository> repositories = parseRepositories(response.body());
        listCache = new Cache<>(repositories, now);
        return repositories;
    }

    /** Baixa o README bruto (Markdown), com cache. Retorna "" se não existir. */
    String getReadme(String repository) {
        if (repository == null || !REPO_NAME.matcher(repository).matches()) {
            return "";
        }

        String key = repository.toLowerCase(Locale.ROOT);
        long now = System.nanoTime();
        Cache<String> cached = readmeCache.get(key);
        if (cached != null && now - cached.loadedAtNanos() < readmeTtlNanos) {
            return cached.value();
        }

        HttpResponse<String> response = send(
                "/repos/" + trim(properties.getGithubUser()) + "/" + repository + "/readme",
                GITHUB_RAW,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8)
        );

        if (response.statusCode() == 404) {
            readmeCache.put(key, new Cache<>("", now));
            return "";
        }
        if (response.statusCode() != 200) {
            throw new GitHubException("GitHub API respondeu HTTP " + response.statusCode());
        }

        String readme = truncate(response.body(), properties.getGithubMaxReadmeChars());
        readmeCache.put(key, new Cache<>(readme, now));
        return readme;
    }

    private List<GitHubRepository> parseRepositories(String json) {
        JsonNode root;
        try {
            root = mapper.readTree(json);
        } catch (IOException error) {
            throw new GitHubException("GitHub retornou JSON inválido", error);
        }

        if (!root.isArray()) {
            throw new GitHubException("GitHub retornou uma lista de repositórios inválida");
        }

        List<GitHubRepository> repositories = new ArrayList<>();
        for (JsonNode repository : root) {
            if (repository.path("fork").asBoolean(false)) {
                continue;
            }

            String name = repository.path("name").asText("").trim();
            if (name.isEmpty()) {
                continue;
            }

            List<String> topics = new ArrayList<>();
            JsonNode topicsNode = repository.path("topics");
            if (topicsNode.isArray()) {
                for (JsonNode topic : topicsNode) {
                    if (topic.isTextual() && !topic.asText().isBlank()) {
                        topics.add(topic.asText());
                    }
                }
            }

            repositories.add(new GitHubRepository(
                    name,
                    repository.path("description").asText(""),
                    repository.path("html_url").asText(""),
                    repository.path("language").asText(""),
                    List.copyOf(topics),
                    repository.path("stargazers_count").asInt(0),
                    repository.path("pushed_at").asText("")
            ));
        }

        return List.copyOf(repositories);
    }

    /** Detecta até N repositórios citados na pergunta (aceita "ia_study" ou "ia study"). */
    private List<String> detectMentionedRepositories(String message, List<GitHubRepository> repositories) {
        if (message == null || message.isBlank()) {
            return List.of();
        }

        String lower = message.toLowerCase(Locale.ROOT);
        int limit = Math.max(1, properties.getGithubMaxMentions());
        List<String> hits = new ArrayList<>();

        for (GitHubRepository repository : repositories) {
            String name = repository.name().toLowerCase(Locale.ROOT);
            String slug = name.replaceAll("[-_.]+", " ").trim();
            boolean mentioned = lower.contains(name) || (slug.length() > 3 && lower.contains(slug));
            if (mentioned) {
                hits.add(repository.name());
                if (hits.size() >= limit) {
                    break;
                }
            }
        }

        return hits;
    }

    private <T> HttpResponse<T> send(
            String path,
            String accept,
            HttpResponse.BodyHandler<T> handler
    ) {
        String baseUrl = trim(properties.getGithubApiBaseUrl()).replaceAll("/+$", "");
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(Math.max(1, properties.getGithubTimeoutSeconds())))
                .header("Accept", accept)
                .header("X-GitHub-Api-Version", "2022-11-28")
                .header("User-Agent", "portfolio-agente-java")
                .GET();

        String token = trim(properties.getGithubToken());
        if (!token.isEmpty()) {
            builder.header("Authorization", "Bearer " + token);
        }

        try {
            if (calls.incrementAndGet() % 1000 == 0) {
                cleanupReadmeCache();
            }
            return http.send(builder.build(), handler);
        } catch (IOException error) {
            throw new GitHubException("Falha de comunicação com o GitHub", error);
        } catch (InterruptedException error) {
            Thread.currentThread().interrupt();
            throw new GitHubException("Consulta ao GitHub interrompida", error);
        }
    }

    private void cleanupReadmeCache() {
        long now = System.nanoTime();
        readmeCache.entrySet().removeIf(entry -> now - entry.getValue().loadedAtNanos() >= readmeTtlNanos);
    }

    private String truncate(String value, int maxChars) {
        if (value == null) {
            return "";
        }
        int limit = Math.max(0, maxChars);
        return value.length() <= limit ? value : value.substring(0, limit) + "…";
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    private record Cache<T>(T value, long loadedAtNanos) {
    }
}
