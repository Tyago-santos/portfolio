package com.tiagosantos.agente.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.ArrayList;
import java.util.List;

/**
 * Configuração do agente, ligada ao prefixo {@code agente} do application.yml.
 */
@ConfigurationProperties(prefix = "agente")
public class AgenteProperties {

    /** Chave principal da Gemini API (pode ser uma lista separada por vírgula). */
    private List<String> geminiApiKeys = new ArrayList<>();

    /** Chaves extras usadas quando a principal atinge a cota. */
    private List<String> geminiFallbackKeys = new ArrayList<>();

    /** Modelo Gemini usado nas respostas. */
    private String geminiModel = "gemini-2.5-flash";

    /** Base da API Gemini (permite trocar por um mock em testes). */
    private String geminiApiBaseUrl = "https://generativelanguage.googleapis.com/v1beta";

    private double geminiTemperature = 0.5;

    private int geminiMaxOutputTokens = 900;

    /** Tempo máximo de uma chamada à Gemini, em segundos. */
    private int geminiTimeoutSeconds = 60;

    /** Origens liberadas no CORS (separadas por vírgula no application.yml). */
    private List<String> allowedOrigins = new ArrayList<>();

    private int rateLimitMaxRequests = 12;

    private long rateLimitWindowMs = 60_000;

    /** Usuário do GitHub cujos repositórios entram no contexto. */
    private String githubUser = "Tyago-santos";

    /** Token opcional do GitHub (aumenta o limite de requisições). */
    private String githubToken = "";

    private String githubApiBaseUrl = "https://api.github.com";

    private int githubTimeoutSeconds = 10;

    private long githubCacheTtlSeconds = 600;

    private long githubReadmeCacheTtlSeconds = 86_400;

    private int githubMaxReadmeChars = 4000;

    private int githubMaxMentions = 2;

    public List<String> getGeminiApiKeys() {
        return geminiApiKeys;
    }

    public void setGeminiApiKeys(List<String> geminiApiKeys) {
        this.geminiApiKeys = geminiApiKeys == null ? new ArrayList<>() : geminiApiKeys;
    }

    public List<String> getGeminiFallbackKeys() {
        return geminiFallbackKeys;
    }

    public void setGeminiFallbackKeys(List<String> geminiFallbackKeys) {
        this.geminiFallbackKeys = geminiFallbackKeys == null ? new ArrayList<>() : geminiFallbackKeys;
    }

    public String getGeminiModel() {
        return geminiModel;
    }

    public void setGeminiModel(String geminiModel) {
        this.geminiModel = geminiModel;
    }

    public String getGeminiApiBaseUrl() {
        return geminiApiBaseUrl;
    }

    public void setGeminiApiBaseUrl(String geminiApiBaseUrl) {
        this.geminiApiBaseUrl = geminiApiBaseUrl;
    }

    public double getGeminiTemperature() {
        return geminiTemperature;
    }

    public void setGeminiTemperature(double geminiTemperature) {
        this.geminiTemperature = geminiTemperature;
    }

    public int getGeminiMaxOutputTokens() {
        return geminiMaxOutputTokens;
    }

    public void setGeminiMaxOutputTokens(int geminiMaxOutputTokens) {
        this.geminiMaxOutputTokens = geminiMaxOutputTokens;
    }

    public int getGeminiTimeoutSeconds() {
        return geminiTimeoutSeconds;
    }

    public void setGeminiTimeoutSeconds(int geminiTimeoutSeconds) {
        this.geminiTimeoutSeconds = geminiTimeoutSeconds;
    }

    public List<String> getAllowedOrigins() {
        return allowedOrigins;
    }

    public void setAllowedOrigins(List<String> allowedOrigins) {
        this.allowedOrigins = allowedOrigins == null ? new ArrayList<>() : allowedOrigins;
    }

    public int getRateLimitMaxRequests() {
        return rateLimitMaxRequests;
    }

    public void setRateLimitMaxRequests(int rateLimitMaxRequests) {
        this.rateLimitMaxRequests = rateLimitMaxRequests;
    }

    public long getRateLimitWindowMs() {
        return rateLimitWindowMs;
    }

    public void setRateLimitWindowMs(long rateLimitWindowMs) {
        this.rateLimitWindowMs = rateLimitWindowMs;
    }

    public String getGithubUser() {
        return githubUser;
    }

    public void setGithubUser(String githubUser) {
        this.githubUser = githubUser;
    }

    public String getGithubToken() {
        return githubToken;
    }

    public void setGithubToken(String githubToken) {
        this.githubToken = githubToken;
    }

    public String getGithubApiBaseUrl() {
        return githubApiBaseUrl;
    }

    public void setGithubApiBaseUrl(String githubApiBaseUrl) {
        this.githubApiBaseUrl = githubApiBaseUrl;
    }

    public int getGithubTimeoutSeconds() {
        return githubTimeoutSeconds;
    }

    public void setGithubTimeoutSeconds(int githubTimeoutSeconds) {
        this.githubTimeoutSeconds = githubTimeoutSeconds;
    }

    public long getGithubCacheTtlSeconds() {
        return githubCacheTtlSeconds;
    }

    public void setGithubCacheTtlSeconds(long githubCacheTtlSeconds) {
        this.githubCacheTtlSeconds = githubCacheTtlSeconds;
    }

    public long getGithubReadmeCacheTtlSeconds() {
        return githubReadmeCacheTtlSeconds;
    }

    public void setGithubReadmeCacheTtlSeconds(long githubReadmeCacheTtlSeconds) {
        this.githubReadmeCacheTtlSeconds = githubReadmeCacheTtlSeconds;
    }

    public int getGithubMaxReadmeChars() {
        return githubMaxReadmeChars;
    }

    public void setGithubMaxReadmeChars(int githubMaxReadmeChars) {
        this.githubMaxReadmeChars = githubMaxReadmeChars;
    }

    public int getGithubMaxMentions() {
        return githubMaxMentions;
    }

    public void setGithubMaxMentions(int githubMaxMentions) {
        this.githubMaxMentions = githubMaxMentions;
    }
}
