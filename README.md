# Portfólio | Tiago Santos

![Retrato de Tiago Santos](assets/perfil.webp)

Site pessoal de **Tiago Santos** — desenvolvedor Full Stack com experiência na Vittal Web e
estudante de Sistemas de Informação (Unex, 1º semestre), em Vitória da Conquista/BA.

Uma página única que apresenta quem ele é, o que constrói e os seis projetos publicados
com link ao vivo e repositório.

## Sobre o site

Site estático de página única, escrito à mão em HTML, CSS e JavaScript — **sem framework,
sem build e sem dependência de CDN em runtime**. A raiz do repositório é o próprio site.

Seções: `#top` (hero) → `#sobre` → `#experiencia` → `#projetos` → `#stack` → `#formacao`
→ `#contato`.

### Direção visual

Sistema editorial em cima de uma base clara (`#f9f9f7`) alternando com faixas escuras
(`#0a0a0c`): tipografia grande, seções numeradas, granulado sutil, marquee e uma faixa de
stack com rolagem horizontal. O HUD fixo usa `mix-blend-mode: difference` para se manter
legível sobre qualquer fundo.

- **Display:** Space Grotesk (self-hosted)
- **Texto:** Inter (self-hosted)
- **Mono:** JetBrains Mono (self-hosted)

### Movimento

Todo o efeito é progressivo: o conteúdo aparece sem JavaScript e toda animação é
desligada em `prefers-reduced-motion: reduce`. Entrada em cascata dos cards, letras do
título em stagger, barra de progresso da leitura, revelação por recorte das imagens,
revelação localizada da cor natural das fotos e degradê colorido nos textos sob o ponteiro,
além do parallax contínuo dos títulos decorativos das seções — tudo em JS vanilla, com
`requestAnimationFrame` e listeners `passive`. A preloader da primeira visita é ativada
apenas com JavaScript e aparece antes do conteúdo; começa mostrando apenas "TS", as duas
letras se separam suavemente e, em seguida, o nome se completa até "TIAGO SANTOS".
Permanece por pelo menos quatro segundos, desaparece após o carregamento da página e tem
um limite de segurança de oito segundos; sem JavaScript, o conteúdo continua disponível
normalmente.

## Agente de IA

O site tem um chat flutuante que responde perguntas sobre o Tiago: perfil, projetos,
stack, experiência e repositórios do GitHub. O backend fica em `backend-java/`
(**Java 17 + Spring Boot + Gemini**) e não é servido pelo host estático.

- Base curada em Markdown (`backend-java/src/main/resources/knowledge/`).
- **GitHub ao vivo**: lista os repositórios públicos do perfil e baixa o README dos
  repositórios citados na pergunta (com cache para respeitar o limite da API).
- Respostas de tamanho médio (~80–160 palavras), streaming via SSE, sugestões de
  perguntas e histórico da conversa.
- Chave da Gemini e token do GitHub ficam somente no servidor, com rotação de chaves,
  rate limit por IP, CORS restrito e validação de entrada.

O widget usa `http://localhost:8080` em `localhost` e a URL definida em
`<meta name="agente-api-url">` em produção. Instruções de execução, variáveis de
ambiente e deploy: [`backend-java/README.md`](backend-java/README.md).

## Rodando localmente

```bash
# qualquer servidor estático, na raiz do repo
python3 -m http.server 8000
# ou
npx serve .
```

Abra <http://localhost:8000>.

## Testes

Suíte de integridade, estrutura, conteúdo e movimento em Node.js puro — zero
dependências, sem `package.json`.

```bash
node --test tests/*.test.mjs
```

Os testes verificam, entre outras coisas: ausência de CDN externa, assets referenciados
que existem, hierarquia de headings, alt e dimensões de toda imagem, âncoras internas
válidas, fatos reais (projetos, links, formação, localização), ausência de métricas
fabricadas e a garantia de que o conteúdo continua visível sem JavaScript.

O backend Java tem suíte própria (controllers, validação, rate limit, SSE, Gemini,
GitHub e cache), sem chamar APIs reais:

```bash
cd backend-java && ./mvnw test
```

## Deploy

O site é publicado na Render apontando para a raiz do repositório — não há etapa de
build. O domínio canônico está em `<link rel="canonical">` no `<head>`.

O backend do agente é um serviço separado, publicado a partir de `backend-java/`
(Docker ou runtime Java na Render). Depois do deploy, ajuste a URL em
`<meta name="agente-api-url">` e libere a origem do site em `ALLOWED_ORIGINS`.
Passo a passo em [`backend-java/README.md`](backend-java/README.md).

## Contato

- LinkedIn: <https://www.linkedin.com/in/tiago-santos-b10165376/>
- GitHub: <https://github.com/Tyago-santos>
- Instagram: <https://www.instagram.com/tiago_skywalker/>
- Facebook: <https://www.facebook.com/osmon.santos.9>
- E-mail: <mailto:xlzthyago@gmail.com>
