/* ============================================================================
   AGENTE DE IA — chat do portfólio
   Consome a API Java (Spring Boot + Gemini). Sem framework, sem innerHTML.
   ========================================================================== */
(() => {
  "use strict";

  const root = document.querySelector("[data-agente]");
  if (!root) return;

  const toggle = root.querySelector("[data-agente-toggle]");
  const panel = root.querySelector("[data-agente-painel]");
  const closeButton = root.querySelector("[data-agente-fechar]");
  const resetButton = root.querySelector("[data-agente-limpar]");
  const messagesEl = root.querySelector("[data-agente-mensagens]");
  const intro = root.querySelector("[data-agente-intro]");
  const suggestionsEl = root.querySelector("[data-agente-sugestoes]");
  const form = root.querySelector("[data-agente-form]");
  const input = root.querySelector("[data-agente-campo]");
  const sendButton = root.querySelector("[data-agente-enviar]");
  const toggleLabel = root.querySelector("[data-agente-toggle-label]");

  if (!toggle || !panel || !form || !input || !messagesEl) return;

  const MAX_HISTORY = 6;
  const SAFE_ERROR = /^(Não foi possível|Muitas requisições|O assistente|Mensagem|Histórico)/;
  const FALLBACK_SUGGESTIONS = [
    "Quem é Tiago Santos?",
    "Quais projetos ele já desenvolveu?",
    "Quais tecnologias ele domina?",
    "Qual a experiência dele com IA?",
    "Como entro em contato com ele?",
  ];
  const FRIENDLY_ERROR = "Não foi possível responder agora. Verifique sua conexão e tente novamente.";

  const meta = document.querySelector('meta[name="agente-api-url"]');
  const isLocal = /^(localhost|127\.0\.0\.1|\[::1\])$/.test(window.location.hostname)
    || window.location.protocol === "file:";
  const configured = (window.TIAGO_AGENTE_API_URL
    || (isLocal ? "http://localhost:8080" : (meta && meta.getAttribute("content")) || ""))
    .replace(/\/+$/, "");

  const history = [];
  let busy = false;
  let suggestionsLoaded = false;
  let activeController = null;

  const reduceMotion = () =>
    window.matchMedia && window.matchMedia("(prefers-reduced-motion: reduce)").matches;

  /* ── Renderização segura (textContent + nós do DOM) ─────────────────── */

  function isSafeUrl(url) {
    return /^https?:\/\//i.test(url);
  }

  function createLink(url, label) {
    const anchor = document.createElement("a");
    anchor.href = url;
    anchor.textContent = label || url;
    anchor.target = "_blank";
    anchor.rel = "noopener noreferrer";
    return anchor;
  }

  function appendInline(parent, text) {
    const pattern = /(\*\*[^*]+\*\*)|(`[^`]+`)|(\[[^\]]+\]\((https?:\/\/[^)\s]+)\))|(https?:\/\/[^\s<>()]+)/g;
    let lastIndex = 0;
    let match;

    while ((match = pattern.exec(text)) !== null) {
      if (match.index > lastIndex) {
        parent.appendChild(document.createTextNode(text.slice(lastIndex, match.index)));
      }

      if (match[1]) {
        const strong = document.createElement("strong");
        strong.textContent = match[1].slice(2, -2);
        parent.appendChild(strong);
      } else if (match[2]) {
        const code = document.createElement("code");
        code.textContent = match[2].slice(1, -1);
        parent.appendChild(code);
      } else if (match[3] && match[4]) {
        const label = match[3].slice(1, match[3].indexOf("]("));
        if (isSafeUrl(match[4])) {
          parent.appendChild(createLink(match[4], label));
        } else {
          parent.appendChild(document.createTextNode(match[3]));
        }
      } else if (match[5]) {
        let url = match[5];
        let trailing = "";
        const punctuation = /[.,;:!?]+$/;
        const tail = punctuation.exec(url);
        if (tail) {
          trailing = tail[0];
          url = url.slice(0, -trailing.length);
        }
        if (url.endsWith(")") && !url.includes("(")) {
          trailing = ")" + trailing;
          url = url.slice(0, -1);
        }
        if (isSafeUrl(url)) {
          parent.appendChild(createLink(url));
        } else {
          parent.appendChild(document.createTextNode(url));
        }
        if (trailing) parent.appendChild(document.createTextNode(trailing));
      }

      lastIndex = pattern.lastIndex;
    }

    if (lastIndex < text.length) {
      parent.appendChild(document.createTextNode(text.slice(lastIndex)));
    }
  }

  /** Converte um subconjunto de Markdown em nós do DOM, sem innerHTML. */
  function buildRichText(text) {
    const fragment = document.createDocumentFragment();
    const lines = String(text).replace(/\r\n?/g, "\n").split("\n");
    let paragraph = null;
    let list = null;

    const closeParagraph = () => {
      paragraph = null;
    };
    const closeList = () => {
      list = null;
    };

    for (const rawLine of lines) {
      const line = rawLine.trimEnd();

      if (!line.trim()) {
        closeParagraph();
        closeList();
        continue;
      }

      if (/^\s*[-*]\s+/.test(line)) {
        closeParagraph();
        if (!list) {
          list = document.createElement("ul");
          list.className = "agente__lista";
          fragment.appendChild(list);
        }
        const item = document.createElement("li");
        appendInline(item, line.replace(/^\s*[-*]\s+/, ""));
        list.appendChild(item);
        continue;
      }

      closeList();

      const heading = /^\s*#{1,6}\s+(.*)$/.exec(line);
      if (heading) {
        closeParagraph();
        const title = document.createElement("p");
        title.className = "agente__subtitulo";
        appendInline(title, heading[1]);
        fragment.appendChild(title);
        continue;
      }

      if (!paragraph) {
        paragraph = document.createElement("p");
        paragraph.className = "agente__paragrafo";
        fragment.appendChild(paragraph);
      } else {
        paragraph.appendChild(document.createTextNode(" "));
      }
      appendInline(paragraph, line.trim());
    }

    return fragment;
  }

  function setMessageText(message, text) {
    message.bubble.replaceChildren(buildRichText(text));
  }

  function appendNote(message, text) {
    const note = document.createElement("span");
    note.className = "agente__nota";
    note.textContent = text;
    message.bubble.appendChild(note);
  }

  function addMessage(role, text) {
    const wrapper = document.createElement("div");
    wrapper.className = `agente__msg agente__msg--${role}`;

    const bubble = document.createElement("div");
    bubble.className = "agente__bubble";

    wrapper.appendChild(bubble);
    messagesEl.appendChild(wrapper);
    const message = { root: wrapper, bubble };
    setMessageText(message, text);
    scrollToBottom();
    return message;
  }

  function scrollToBottom() {
    messagesEl.scrollTop = messagesEl.scrollHeight;
    window.requestAnimationFrame(() => {
      messagesEl.scrollTop = messagesEl.scrollHeight;
    });
  }

  /* ── Estado da interface ────────────────────────────────────────────── */

  function setBusy(next) {
    busy = next;
    input.disabled = next;
    if (sendButton) {
      sendButton.disabled = next;
      sendButton.textContent = next ? "..." : "Enviar";
    }
    messagesEl.setAttribute("aria-busy", String(next));
  }

  function setOpen(open) {
    panel.hidden = !open;
    root.classList.toggle("is-open", open);
    toggle.setAttribute("aria-expanded", String(open));
    toggle.setAttribute("aria-label", open ? "Fechar assistente" : "Abrir assistente de IA");
    if (toggleLabel) {
      toggleLabel.textContent = open ? "Fechar" : "Pergunte à IA";
    }

    if (open) {
      loadSuggestions();
      autoGrow();
      window.setTimeout(() => input.focus(), 40);
      scrollToBottom();
    } else if (panel.contains(document.activeElement)) {
      toggle.focus();
    }
  }

  function autoGrow() {
    input.style.height = "auto";
    input.style.height = `${Math.min(input.scrollHeight, 160)}px`;
  }

  function friendlyError(error) {
    const text = error && error.message ? error.message : "";
    return SAFE_ERROR.test(text) ? text : FRIENDLY_ERROR;
  }

  function startConversation() {
    if (intro) intro.hidden = true;
    suggestionsEl.hidden = true;
  }

  /* ── Rede ──────────────────────────────────────────────────────────── */

  async function requestChat(message, turns, signal) {
    const response = await fetch(`${configured}/api/chat`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ message, history: turns }),
      signal,
    });

    const data = await response.json().catch(() => ({}));
    if (!response.ok) {
      throw new Error(data.error || FRIENDLY_ERROR);
    }
    return data.reply || "";
  }

  async function streamChat(message, turns, onDelta, signal) {
    const response = await fetch(`${configured}/api/chat/stream`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ message, history: turns }),
      signal,
    });

    if (!response.ok) {
      const data = await response.json().catch(() => ({}));
      throw new Error(data.error || FRIENDLY_ERROR);
    }

    const contentType = response.headers.get("content-type") || "";
    if (!contentType.includes("text/event-stream") || !response.body) {
      const data = await response.json().catch(() => ({}));
      if (data.reply) {
        onDelta(data.reply);
        return data.reply;
      }
      throw new Error(data.error || FRIENDLY_ERROR);
    }

    const reader = response.body.getReader();
    const decoder = new TextDecoder();
    let buffer = "";
    let fullText = "";

    for (;;) {
      const { done, value } = await reader.read();
      if (done) break;

      buffer += decoder.decode(value, { stream: true });
      const events = buffer.split("\n\n");
      buffer = events.pop() || "";

      for (const event of events) {
        for (const line of event.split("\n")) {
          if (!line.startsWith("data:")) continue;

          let payload;
          try {
            payload = JSON.parse(line.slice(5).trim());
          } catch {
            continue;
          }

          if (payload.error) {
            throw new Error(payload.error);
          }
          if (payload.delta) {
            fullText += payload.delta;
            onDelta(fullText);
          }
        }
      }
    }

    return fullText;
  }

  /* ── Envio ─────────────────────────────────────────────────────────── */

  async function send(rawText) {
    const message = String(rawText || "").trim();
    if (!message || busy) return;

    if (!configured) {
      startConversation();
      const warning = addMessage("model", "");
      warning.root.classList.add("is-error");
      setMessageText(warning, "O assistente ainda não está configurado neste ambiente.");
      return;
    }

    startConversation();
    setBusy(true);

    const turns = history.slice(-MAX_HISTORY).map((turn) => ({
      role: turn.role,
      content: turn.content,
    }));

    addMessage("user", message);
    history.push({ role: "user", content: message });

    const assistant = addMessage("model", "");
    assistant.root.classList.add("is-pending");
    input.value = "";
    autoGrow();

    activeController = new AbortController();
    let fullText = "";

    try {
      try {
        fullText = await streamChat(
          message,
          turns,
          (partial) => {
            fullText = partial;
            setMessageText(assistant, partial);
            scrollToBottom();
          },
          activeController.signal
        );
      } catch (streamError) {
        if (streamError.name === "AbortError") throw streamError;
        if (fullText.trim()) throw streamError;
        fullText = await requestChat(message, turns, activeController.signal);
        setMessageText(assistant, fullText);
      }

      if (!fullText.trim()) {
        throw new Error("O assistente não retornou uma resposta.");
      }

      assistant.root.classList.remove("is-pending");
      setMessageText(assistant, fullText);
      history.push({ role: "model", content: fullText });

      while (history.length > MAX_HISTORY) {
        history.shift();
      }
    } catch (error) {
      if (error.name === "AbortError") {
        return;
      }

      // Mantém o histórico alternando user/model: remove a pergunta sem resposta.
      if (history.length && history[history.length - 1].role === "user") {
        history.pop();
      }

      assistant.root.classList.remove("is-pending");

      if (fullText.trim()) {
        setMessageText(assistant, fullText);
        appendNote(assistant, "A conexão foi interrompida. Resposta parcial acima.");
      } else {
        assistant.root.classList.add("is-error");
        setMessageText(assistant, friendlyError(error));
      }
    } finally {
      activeController = null;
      setBusy(false);
      assistant.root.classList.remove("is-pending");
      scrollToBottom();
      input.focus();
    }
  }

  /* ── Sugestões ─────────────────────────────────────────────────────── */

  function renderSuggestions(items) {
    suggestionsEl.replaceChildren();
    for (const text of items) {
      const button = document.createElement("button");
      button.type = "button";
      button.className = "agente__sugestao";
      button.textContent = text;
      button.addEventListener("click", () => send(text));
      suggestionsEl.appendChild(button);
    }
  }

  async function loadSuggestions() {
    if (suggestionsLoaded) return;
    suggestionsLoaded = true;

    let items = FALLBACK_SUGGESTIONS;
    if (configured) {
      try {
        const response = await fetch(`${configured}/api/suggestions`, {
          headers: { Accept: "application/json" },
        });
        if (response.ok) {
          const data = await response.json();
          if (Array.isArray(data.suggestions) && data.suggestions.length) {
            items = data.suggestions.filter((item) => typeof item === "string" && item.trim());
          }
        }
      } catch {
        // mantém as sugestões locais
      }
    }

    renderSuggestions(items);
  }

  /* ── Eventos ───────────────────────────────────────────────────────── */

  toggle.addEventListener("click", () => setOpen(panel.hidden));
  if (closeButton) {
    closeButton.addEventListener("click", () => setOpen(false));
  }

  if (resetButton) {
    resetButton.addEventListener("click", () => {
      if (activeController) activeController.abort();
      history.length = 0;
      messagesEl.replaceChildren(intro);
      if (intro) intro.hidden = false;
      suggestionsEl.hidden = false;
      input.value = "";
      autoGrow();
      input.focus();
    });
  }

  form.addEventListener("submit", (event) => {
    event.preventDefault();
    send(input.value);
  });

  input.addEventListener("input", autoGrow);
  input.addEventListener("keydown", (event) => {
    if (event.key === "Enter" && !event.shiftKey && !event.isComposing) {
      event.preventDefault();
      if (typeof form.requestSubmit === "function") {
        form.requestSubmit();
      } else {
        send(input.value);
      }
    }
  });

  document.addEventListener("keydown", (event) => {
    if (event.key === "Escape" && !panel.hidden) {
      setOpen(false);
    }
  });

  if (reduceMotion()) {
    scrollToBottom();
  }

  // Estado inicial sempre fechado, mesmo que o navegador restaure o foco.
  panel.hidden = true;
  root.classList.remove("is-open");
  toggle.setAttribute("aria-expanded", "false");
  toggle.setAttribute("aria-label", "Abrir assistente de IA");
  if (toggleLabel) toggleLabel.textContent = "Pergunte à IA";
  root.hidden = false;
})();
