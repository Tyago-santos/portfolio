package com.tiagosantos.agente.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tiagosantos.agente.config.AgenteProperties;
import com.tiagosantos.agente.exception.ApiExceptionHandler;
import com.tiagosantos.agente.exception.GeminiException;
import com.tiagosantos.agente.service.GeminiClient;
import com.tiagosantos.agente.service.RateLimiter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.asyncDispatch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class ChatControllerTest {

    private GeminiClient gemini;
    private ObjectMapper mapper;
    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        gemini = mock(GeminiClient.class);
        mapper = new ObjectMapper();
        mockMvc = build(100);
    }

    private MockMvc build(int rateLimitMax) {
        AgenteProperties properties = new AgenteProperties();
        properties.setRateLimitMaxRequests(rateLimitMax);
        properties.setRateLimitWindowMs(60_000);
        properties.setGeminiTimeoutSeconds(5);

        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();

        ChatController controller = new ChatController(
                gemini,
                new RateLimiter(properties),
                mapper,
                Runnable::run,
                properties
        );

        return MockMvcBuilders.standaloneSetup(controller)
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private String chatJson(String message, int historySize) throws JsonProcessingException {
        List<Map<String, String>> history = new ArrayList<>();
        for (int index = 0; index < historySize; index += 1) {
            history.add(Map.of(
                    "role", index % 2 == 0 ? "user" : "model",
                    "content", "mensagem " + index
            ));
        }
        return mapper.writeValueAsString(Map.of("message", message, "history", history));
    }

    @Test
    void healthRespondeOk() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ok"));
    }

    @Test
    void suggestionsTrazPerguntasProntas() throws Exception {
        mockMvc.perform(get("/api/suggestions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.suggestions.length()").value(5))
                .andExpect(jsonPath("$.suggestions[0]").value("Quem é Tiago Santos?"));
    }

    @Test
    void chatDevolveARespostaDoModelo() throws Exception {
        when(gemini.generateReply(eq("Quem é Tiago?"), anyList())).thenReturn("Tiago é desenvolvedor.");

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson("Quem é Tiago?", 0)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.reply").value("Tiago é desenvolvedor."));
    }

    @Test
    void mensagemVaziaRetorna400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson("   ", 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Mensagem não pode ficar vazia"));
    }

    @Test
    void mensagemLongaRetorna400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson("a".repeat(2001), 0)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Mensagem muito longa"));
    }

    @Test
    void historicoLongoRetorna400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson("Oi", 11)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Histórico muito longo"));
    }

    @Test
    void papelInvalidoNoHistoricoRetorna400() throws Exception {
        String body = """
                {"message":"Oi","history":[{"role":"admin","content":"tentativa"}]}
                """;

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Papel da mensagem inválido"));
    }

    @Test
    void jsonInvalidoRetorna400() throws Exception {
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{isso não é json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("JSON inválido"));
    }

    @Test
    void falhaDoModeloRetorna503SemVazarDetalhes() throws Exception {
        when(gemini.generateReply(anyString(), anyList()))
                .thenThrow(new GeminiException("detalhe interno secreto"));

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson("Oi", 0)))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.error")
                        .value("Não foi possível responder agora. Tente novamente em instantes."));
    }

    @Test
    void rateLimitRetorna429ComRetryAfter() throws Exception {
        mockMvc = build(1);
        when(gemini.generateReply(anyString(), anyList())).thenReturn("ok");

        String body = chatJson("Oi", 0);
        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/chat")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists(HttpHeaders.RETRY_AFTER))
                .andExpect(jsonPath("$.error")
                        .value("Muitas requisições. Aguarde um pouco e tente novamente."));
    }

    @Test
    void streamEntregaOsPedacosEDone() throws Exception {
        when(gemini.isConfigured()).thenReturn(true);
        doAnswer(invocation -> {
            Consumer<String> onDelta = invocation.getArgument(2);
            onDelta.accept("Olá");
            onDelta.accept(" mundo");
            return null;
        }).when(gemini).streamReply(eq("Oi"), anyList(), any());

        MvcResult result = mockMvc.perform(post("/api/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson("Oi", 0)))
                .andExpect(status().isOk())
                .andExpect(request().asyncStarted())
                .andReturn();

        mockMvc.perform(asyncDispatch(result))
                .andExpect(status().isOk())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"delta\":\"Olá\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"delta\":\" mundo\"")))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("\"done\":true")));
    }

    @Test
    void streamSemChaveRetorna503AntesDeAbrirConexao() throws Exception {
        when(gemini.isConfigured()).thenReturn(false);

        mockMvc.perform(post("/api/chat/stream")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(chatJson("Oi", 0)))
                .andExpect(status().isServiceUnavailable());
    }
}
