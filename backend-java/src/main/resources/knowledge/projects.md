# Projetos de Tiago Santos

**Projetos em destaque (os principais):** Gnosis IA, Polearn, Nexus CRM, Libras IA e Domino Vittas.
Quando perguntarem pelos projetos principais, em destaque ou mais importantes, liste **apenas esses cinco**, com descrição e link do repositório, nessa ordem. Os projetos abaixo são complementares e só devem aparecer quando a pergunta for específica por eles.

---

## 1. Gnosis IA (ia_study)
- **Destaque:** sim
- **Repositório:** https://github.com/Tyago-santos/ia_study
- **Demo:** https://ia-study-wheat.vercel.app
- **O que é:** plataforma de estudos com Inteligência Artificial. O usuário envia o conteúdo que quer estudar e a IA gera materiais de estudo a partir dele (resumos, flashcards, quizzes e mapas mentais).
- **Funcionalidades:** geração de materiais de estudo por IA, aplicação web + aplicativo mobile, servidor MCP e geração de quizzes a partir do conteúdo enviado.
- **Stack:** Node.js, PostgreSQL, React e React Native (aplicação web + mobile), TypeScript, Prisma, Gemini, Docker, Vitest.
- **Status:** em evolução.

## 2. Polearn
- **Destaque:** sim
- **Repositório:** https://github.com/Tyago-santos/polearn
- **Demo:** https://polearn.onrender.com
- **O que é:** plataforma de aprendizado de idiomas com questões geradas por Inteligência Artificial — inglês, mandarim, francês, alemão e outros.
- **Funcionalidades:** atividades práticas de leitura e escrita, questões geradas por IA, progresso do aluno, interface com componentes arrastáveis (drag and drop) e evolução contínua no dia a dia.
- **Stack:** React 19, TypeScript, Vite, TanStack Router, Tailwind CSS 4, Firebase, Zustand, Google Gemini API, React Hook Form, ESLint.

## 3. Nexus CRM
- **Destaque:** sim
- **Repositório:** https://github.com/Tyago-santos/nexus-crm
- **O que é:** CRM multi-tenant com WhatsApp e agentes de IA para clientes, leads e vendas.
- **Funcionalidades:** autenticação JWT com RBAC (owner, admin, manager, seller, support); clientes, leads e pipeline com 7 estágios; WhatsApp em 3 colunas (manual, copiloto e automático) com Meta Cloud API; assistente de IA para chat, resumo de conversa, qualificação de lead e sugestão de resposta; automações e follow-up via cron HTTP; relatórios e dashboard com funil; multi-tenant com RLS no Supabase e modo demonstração.
- **Arquitetura:** monorepo pnpm com `apps/api` (Fastify) e `apps/web` (SPA React), packages compartilhados (`schemas` Zod, `shared`, `types`) e migrations do Supabase em `supabase/`.
- **Stack:** TypeScript, Fastify, React 19, Vite, Tailwind CSS 4, TanStack Query, Supabase (PostgreSQL + RLS), Google Gemini, Baileys / Meta WhatsApp Cloud API, Zod, Vitest.

## 4. Libras IA
- **Destaque:** sim
- **Repositórios:** https://github.com/Tyago-santos/libras-ai (app + API) e https://github.com/Tyago-santos/libras-ai-react (versão web)
- **Demo:** https://libras-ai-react.vercel.app
- **O que é:** tradutor de português para Libras com avatar 3D — fala, texto e sinais.
- **Funcionalidades:** app Android (Expo) que grava a fala em português, agrupa a fala em frases naturais, transcreve com IA, traduz para Libras pelo VLibras (gov.br) e reproduz a sinalização em um avatar; fila sequencial por sessão preservando a ordem da conversa; métricas de latência da sessão (mediana e p95); backend próprio com sessões, filas e proxy de vídeo.
- **Arquitetura:** monorepo npm workspaces com `apps/api` (Fastify), `apps/mobile` (Expo) e `packages/contracts` (schemas Zod compartilhados).
- **Stack:** TypeScript, React Native, Expo, Fastify, Google Gemini (transcrição), VLibras (gov.br), Zod, styled-components, Vitest.

## 5. Domino Vittas
- **Destaque:** sim
- **Repositório:** https://github.com/Tyago-santos/domino
- **Demo:** https://domino-self-rho.vercel.app
- **O que é:** dashboard de dominó com mesa jogável, estatísticas, ranking e duplas em tempo real.
- **Funcionalidades:** dashboard com indicadores de desempenho; partida de dominó com motor do jogo próprio (baralho e regras testados); ranking e evolução do jogador; duplas sincronizadas em tempo real; estatísticas com gráficos (média de pontos, frequência semanal, duração das partidas); histórico, perfil e configurações; autenticação e dados no Firebase.
- **Arquitetura:** React com arquitetura feature-based — features `dashboard`, `match`, `doubles`, `ranking`, `statistics`, `history`, `profile` e `settings`.
- **Stack:** React 19, TypeScript, Vite, Firebase (Auth + Realtime Database), Tailwind CSS 4, TanStack Query, React Router, React Hook Form + Zod, Recharts, Framer Motion, Vitest.

## 6. Connect Dev
- **Repositório:** https://github.com/Tyago-santos/connect-dev
- **Demo:** https://connect-dev-lm7e.onrender.com
- **O que é:** rede social de estudos para desenvolvedores, construída em Node.js/Express com views server-side Mustache.
- **Funcionalidades:** cadastro/login com sessão e hash de senha (bcryptjs); perfil com edição de dados, avatar e capa enviados ao Supabase Storage; feed de posts com curtidas e comentários; seguir/seguindo e pesquisa de usuários; flash messages de feedback.
- **Arquitetura:** camadas Controller → Service → Repository → banco de dados; views Mustache com partials; sessão com express-session (store MySQL ou Postgres); segurança com Helmet e validação com Zod.
- **Stack:** Node.js, Express, TypeScript, Mustache, MySQL/PostgreSQL, Supabase Storage.

## 7. Promise
- **Repositório:** https://github.com/Tyago-santos/promise
- **Demo:** https://promise-8s8f.onrender.com
- **O que é:** web app de relacionamento para fazer novas amizades e conhecer pessoas dentro de uma comunidade com valores cristãos.
- **Funcionalidades:** criação e gerenciamento de perfil; explorar e conhecer novas pessoas; interface moderna e responsiva; upload e compressão de imagens de perfil; chat em tempo real (Socket.IO); navegação fluida e otimizada.
- **Arquitetura:** monorepo com backend (API REST) e frontend (SPA) separados, cada um com seu próprio package.json; infra com Docker Compose e pnpm.
- **Stack:** Front: React, TypeScript, Vite, TanStack Router/Query, Tailwind CSS 4, React Hook Form, Zustand, Swiper. Back: Node.js + Express, Prisma ORM + PostgreSQL, Socket.IO, JWT + bcrypt, Zod, Multer.

## 8. Pergunta da Igreja SUD (projeto-quiz-sud)
- **Repositório:** https://github.com/Tyago-santos/projeto-quiz-sud
- **Demo:** https://projeto-quiz-sud.vercel.app
- **O que é:** plataforma interativa de quizzes com IA (Google Gemini) para aprender sobre as escrituras sagradas. A IA gera perguntas dinâmicas e o usuário testa seu conhecimento por categoria, com pontuação e ranking.
- **Funcionalidades:** autenticação com Firebase; categorias de estudo (Livro de Mórmon, Doutrina e Convênios, Pérola de Grande Valor, Velho e Novo Testamento); geração automática de perguntas com 4 alternativas; feedback imediato; estatísticas e rankings por tema.
- **Stack:** Next.js 14 (App Router), React 18, Tailwind CSS, Context API, Redux, Firebase Auth, Firestore, Google Gemini API, Zod.

## 9. Report City
- **Repositório:** https://github.com/Tyago-santos/report_city
- **Backend:** https://github.com/Tyago-santos/report_city-backend
- **O que é:** plataforma colaborativa para reportar e acompanhar problemas urbanos (buracos, iluminação quebrada, lixo, alagamentos, semáforos com defeito). Foi a atividade extensionista da faculdade.
- **Funcionalidades:** criar reportes com foto, localização e descrição; feed de reportes da cidade; curtir, descurtir e comentar; seguir a resolução de um reporte; autenticação com validação de formulários.
- **Stack:** Next.js 16 (App Router), React 19, TypeScript, Tailwind CSS 4, shadcn/ui, Radix UI, Lucide, React Hook Form, Zod; testes com Vitest e Testing Library; Docker e GitHub Actions (CI/CD).

## 10. Dev Canil
- **Repositório:** https://github.com/Tyago-santos/dev-canil
- **O que é:** sistema web monolítico de gerenciamento e adoção de animais de estimação.
- **Funcionalidades:** listagem de pets disponíveis para adoção; cadastro e autenticação de usuários; formulário de adoção; upload de imagens dos pets; busca de animais; área restrita para usuários autenticados.
- **Stack:** Node.js, Express, TypeScript, MySQL (mysql2), Mustache, bcrypt, helmet, express-session, zod, multer.

## 11. LMA — Acompanhamento de Pessoas (project_lma + lma-mobile)
- **Repositórios:** https://github.com/Tyago-santos/project_lma (web) e https://github.com/Tyago-santos/lma-mobile (mobile)
- **O que é:** sistema para relatar e acompanhar o progresso das pessoas atendidas pelos missionários da Igreja de Jesus Cristo dos Santos dos Últimos Dias.
- **Funcionalidades:** visualizar evolução pessoal; acompanhar metas e planos; conferir desempenho semanal; organizar por unidade da igreja; monitorar o trabalho dos missionários em tempo real; app mobile (Expo) para inserir planos e metas durante visitas, sincronizando com a web.
- **Stack:** Web: React + Vite, Styled-components, Redux Toolkit, React Router. Mobile: React Native com Expo, Redux Toolkit, React Router. Banco: Firebase.

## 12. Portfólio pessoal (portfolio)
- **Repositório:** https://github.com/Tyago-santos/portfolio
- **Demo:** https://portfolio-tiago-kjf4.onrender.com
- **O que é:** site pessoal de página única escrito à mão em HTML, CSS e JavaScript — sem framework, sem build e sem CDN em runtime. Apresenta quem ele é, o que constrói e os projetos publicados com link ao vivo e repositório.
- **Direção visual:** sistema editorial com base clara (#f9f9f7) alternando com faixas escuras (#0a0a0c), tipografia grande, seções numeradas, granulado sutil, marquee e faixa de stack com rolagem horizontal. Fontes Space Grotesk, Inter e JetBrains Mono self-hosted.
- **Movimento:** animações progressivas desligadas em prefers-reduced-motion, parallax, revelação por recorte, preloader da primeira visita — tudo em JS vanilla com requestAnimationFrame.
- **Testes:** suíte de integridade, estrutura, conteúdo e movimento em Node.js puro (node --test), sem dependências.

## 13. Tiago AI (este chat)
- **Repositório:** https://github.com/Tyago-santos/tiago-ai
- **Chat:** https://tyago-santos.github.io/tiago-ai/
- **O que é:** assistente virtual que responde sobre o perfil, projetos e experiência de Tiago Santos. Frontend em React + TypeScript + Tailwind publicado no GitHub Pages; backend em Node.js + Express com Gemini API hospedado na Render; base de conhecimento em arquivos Markdown.

## 14. Agente do portfólio (backend em Java)
- **Destaque:** não
- **O que é:** assistente de IA integrado diretamente ao portfólio de Tiago Santos. O visitante abre um chat no canto da página e pergunta sobre o perfil, os projetos, a stack e a experiência dele.
- **Funcionalidades:** respostas em streaming (o texto aparece conforme a IA gera), base de conhecimento em Markdown, sugestões de perguntas, histórico curto da conversa, limite de requisições por IP e CORS restrito. A chave da API fica somente no servidor.
- **Stack:** Java 17, Spring Boot, Maven, Google Gemini API; widget em HTML, CSS e JavaScript vanilla no portfólio.

