# Agente de IA do portfólio — backend Java

API em **Java 17 + Spring Boot + Maven** que responde perguntas sobre Tiago Santos
dentro do portfólio. Usa a **Gemini API** para gerar as respostas e combina duas
fontes de contexto:

1. **Base curada em Markdown** (`src/main/resources/knowledge/`): perfil, projetos,
   tecnologias e experiência.
2. **GitHub ao vivo**: lista os repositórios públicos do perfil e baixa o README
   dos repositórios citados na pergunta.

A chave da Gemini e o token do GitHub ficam **somente no servidor**.

## Stack

- Java 17
- Spring Boot 3.5 (Web MVC, Validation)
- Maven (com Maven Wrapper)
- Jackson para JSON
- `java.net.http.HttpClient` para Gemini e GitHub (sem SDK)
- Google Gemini API

## Estrutura

```text
backend-java/
├── src/main/java/com/tiagosantos/agente/
│   ├── config/          # propriedades, CORS, executor do SSE
│   ├── controller/      # /api/health, /api/suggestions, /api/chat, /api/chat/stream
│   ├── dto/             # request/response e validação
│   ├── exception/       # tratamento de erros sem vazar detalhes
│   └── service/         # Gemini, GitHub, base de conhecimento, prompt, rate limit
├── src/main/resources/
│   ├── application.yml
│   └── knowledge/       # profile.md, projects.md, skills.md, experience.md
├── src/test/java/       # testes unitários e de integração com stub HTTP
├── Dockerfile
└── pom.xml
```

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| `GET` | `/api/health` | Health check (`{"status":"ok"}`) |
| `GET` | `/api/suggestions` | Sugestões de perguntas |
| `POST` | `/api/chat` | Resposta completa em JSON |
| `POST` | `/api/chat/stream` | Resposta em streaming via SSE |

Corpo do chat:

```json
{
  "message": "Quais projetos ele já desenvolveu?",
  "history": [
    { "role": "user", "content": "Quem é Tiago?" },
    { "role": "model", "content": "Tiago é..." }
  ]
}
```

Resposta completa: `{"reply":"..."}`.

Streaming: eventos `data:{"delta":"..."}` e, no fim, `data:{"done":true}`.
Em caso de erro no meio do stream: `data:{"error":"..."}`.

## Como funciona

- **Respostas de tamanho médio**: o system prompt pede 80–160 palavras (no máximo
  ~200) e o limite padrão é de 900 tokens de saída.
- **Rotação de chaves**: `GEMINI_API_KEY` + `GEMINI_API_KEY_FALLBACKS`; quando uma
  atinge a cota (HTTP 429 / `RESOURCE_EXHAUSTED`), a próxima é usada.
- **GitHub**: o índice de repositórios fica em cache por 10 minutos e cada README
  por 24 horas. Sem `GITHUB_TOKEN`, a API do GitHub permite 60 requisições/hora.
  Se o GitHub falhar, o agente continua respondendo só com a base curada.
- **Rate limit** por IP em memória (janela fixa), configurável.
- **CORS** restrito às origens configuradas.
- **Validação**: mensagem de até 2.000 caracteres, histórico de até 10 falas de
  até 4.000 caracteres, papéis `user`/`model`.
- **Erros**: o visitante recebe uma mensagem amigável; detalhes internos vão só
  para o log.

## Rodando localmente

```bash
cd backend-java
cp .env.example .env     # preencha GEMINI_API_KEY (e, se quiser, GITHUB_TOKEN)
./mvnw spring-boot:run   # http://localhost:8080
```

O `application.yml` importa o `.env` automaticamente (`spring.config.import`).
Também é possível exportar as variáveis no shell.

Testes:

```bash
./mvnw test
```

A suíte cobre controllers (validação, rate limit, SSE), rotação de chaves Gemini,
streaming, parsing da resposta, cache e falhas do GitHub. Nenhum teste chama a
Gemini ou o GitHub de verdade: um `HttpServer` local faz o papel das APIs.

## Variáveis de ambiente

| Variável | Padrão | Descrição |
|---|---|---|
| `GEMINI_API_KEY` | — | Chave da Gemini (obrigatória em produção) |
| `GEMINI_API_KEY_FALLBACKS` | — | Chaves extras separadas por vírgula |
| `GEMINI_MODEL` | `gemini-2.5-flash` | Modelo usado |
| `GEMINI_MAX_OUTPUT_TOKENS` | `900` | Limite de tokens da resposta |
| `GEMINI_TEMPERATURE` | `0.5` | Criatividade |
| `GEMINI_TIMEOUT_SECONDS` | `60` | Timeout da chamada à Gemini |
| `GITHUB_USER` | `Tyago-santos` | Perfil usado no contexto |
| `GITHUB_TOKEN` | — | Token opcional (5.000 req/h em vez de 60) |
| `GITHUB_CACHE_TTL_SECONDS` | `600` | Cache do índice de repositórios |
| `GITHUB_README_CACHE_TTL_SECONDS` | `86400` | Cache de README |
| `GITHUB_MAX_README_CHARS` | `4000` | Tamanho máximo de README no contexto |
| `GITHUB_MAX_MENTIONS` | `2` | READMEs por pergunta |
| `ALLOWED_ORIGINS` | portfólio + localhost | Origens liberadas no CORS |
| `RATE_LIMIT_MAX` | `12` | Requisições por janela |
| `RATE_LIMIT_WINDOW_MS` | `60000` | Tamanho da janela |
| `PORT` | `8080` | Porta HTTP |

## Deploy na Render

Opção 1 — **Docker** (recomendada): crie um Web Service apontando para
`backend-java`; a Render detecta o `Dockerfile`. Configure as variáveis acima.

Opção 2 — **Java nativo**: root directory `backend-java`,
build `./mvnw -B clean package -DskipTests`,
start `java -jar target/portfolio-agente.jar`, health check `/api/health`.

Depois de publicar, atualize a URL do backend no portfólio:

```html
<meta name="agente-api-url" content="https://SEU-SERVICO.onrender.com" />
```

Em `localhost`, o widget usa `http://localhost:8080` automaticamente. Também é
possível sobrescrever com `window.TIAGO_AGENTE_API_URL` antes de carregar o
`js/agente.js`.

## Segurança

- Nenhuma chave ou token é enviado ao navegador.
- A base de conhecimento não é servida por HTTP.
- CORS restrito, validação de entrada, rate limit por IP e mensagens de erro
  genéricas para o visitante.
