package com.smartinvest.ai.controller;

import com.smartinvest.ai.dto.AiMessage;
import com.smartinvest.ai.dto.ChatRequest;
import com.smartinvest.ai.dto.ChatResponse;
import com.smartinvest.ai.dto.ConversationDetail;
import com.smartinvest.ai.dto.MessageResponse;
import com.smartinvest.ai.orchestration.AgentOrchestrator;
import com.smartinvest.ai.service.ConversationService;
import com.smartinvest.entity.Conversation;
import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.entity.Message;
import com.smartinvest.exception.InvestorProfileNotFoundException;
import com.smartinvest.repository.InvestorProfileRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.mockito.ArgumentCaptor;
import org.springframework.test.web.servlet.MockMvc;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({AgentController.class, ConversationController.class})
class AgentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AgentOrchestrator orchestrator;

    @MockBean
    private ConversationService conversationService;

    @MockBean
    private InvestorProfileRepository investorProfileRepository;

    @Test
    void chatReturnsResponseAndConversationId() throws Exception {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setEmail("test@example.com");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");

        when(investorProfileRepository.findById(1L)).thenReturn(java.util.Optional.of(profile));

        ChatResponse chatResponse = new ChatResponse();
        chatResponse.setResponse("Hello! How can I help?");
        chatResponse.setConversationId(10L);
        chatResponse.setMessageId(20L);

        when(orchestrator.chat(any(), any(), eq(1L))).thenReturn("Hello! How can I help?");
        when(conversationService.getRecentMessages(anyLong(), eq(10))).thenReturn(List.of());
        Conversation conv = new Conversation();
        conv.setId(10L);
        conv.setTitle("Investment Chat");
        conv.setStatus("active");
        when(conversationService.createConversation(anyLong(), any())).thenReturn(conv);
        when(conversationService.saveMessage(anyLong(), any(), any()))
            .thenAnswer(inv -> {
                com.smartinvest.entity.Message m = new com.smartinvest.entity.Message();
                m.setId(20L);
                return m;
            });

        ChatRequest request = new ChatRequest();
        request.setMessage("Hello");
        request.setProfileId(1L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.response").value("Hello! How can I help?"))
            .andExpect(jsonPath("$.conversationId").value(10))
            .andExpect(jsonPath("$.messageId").value(20));

        // The validated request context profileId is passed to the orchestrator.
        verify(orchestrator).chat(eq("Hello"), any(), eq(1L));
        verify(orchestrator, never()).chat(any(), any(), eq(999L));

        // Chat history is windowed to the most recent 10 messages; the full
        // history method is not used by the chat endpoint.
        verify(conversationService).getRecentMessages(eq(10L), eq(10));
        verify(conversationService, never()).getMessages(anyLong());

        // The current user message is saved separately, before the AI call.
        verify(conversationService).saveMessage(eq(10L), eq("user"), eq("Hello"));
        verify(conversationService).saveMessage(eq(10L), eq("assistant"), eq("Hello! How can I help?"));
    }

    @Test
    void chatReturnsBadRequestWhenProfileIdNull() throws Exception {
        ChatRequest request = new ChatRequest();
        request.setMessage("Hello");
        request.setProfileId(null);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void chatReturnsBadRequestWhenMessageBlank() throws Exception {
        ChatRequest request = new ChatRequest();
        request.setMessage("");
        request.setProfileId(1L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
    }

    @Test
    void chatReturnsBadRequestWhenMessageWhitespaceOnly() throws Exception {
        // TC49
        ChatRequest request = new ChatRequest();
        request.setMessage("   ");
        request.setProfileId(1L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orchestrator);
    }

    @Test
    void chatReturnsBadRequestWhenMessageExceedsMaxLength() throws Exception {
        // TC50: frozen expectation is 400 for a 5,000-character message.
        ChatRequest request = new ChatRequest();
        request.setMessage("x".repeat(5000));
        request.setProfileId(1L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orchestrator);
    }

    @Test
    void chatReturnsBadRequestForMalformedJsonBody() throws Exception {
        // TC51
        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{not valid json"))
            .andExpect(status().isBadRequest());
        verifyNoInteractions(orchestrator);
    }

    @Test
    void chatReturnsBadRequestWhenProfileIdNotPositive() throws Exception {
        // TC36: profileId 0 and -1 are rejected by @Positive validation.
        for (long invalidProfileId : new long[]{0L, -1L}) {
            ChatRequest request = new ChatRequest();
            request.setMessage("Hello");
            request.setProfileId(invalidProfileId);

            mockMvc.perform(post("/api/agent/chat")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(orchestrator);
    }

    @Test
    void chatReturnsNotFoundWhenProfileNotFound() throws Exception {
        when(investorProfileRepository.findById(999L)).thenReturn(java.util.Optional.empty());

        ChatRequest request = new ChatRequest();
        request.setMessage("Hello");
        request.setProfileId(999L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isNotFound());
    }

    @Test
    void getConversationReturnsDetail() throws Exception {
        Conversation conversation = new Conversation();
        conversation.setId(1L);
        conversation.setTitle("Investment Chat");
        conversation.setStatus("active");

        when(conversationService.getConversation(1L)).thenReturn(conversation);
        when(conversationService.getMessages(1L)).thenReturn(List.of());

        mockMvc.perform(get("/api/conversations/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.id").value(1))
            .andExpect(jsonPath("$.title").value("Investment Chat"))
            .andExpect(jsonPath("$.status").value("active"));
    }

    @Test
    void getConversationReturnsNotFoundWhenNotFound() throws Exception {
        when(conversationService.getConversation(999L))
            .thenThrow(new IllegalArgumentException("Conversation not found with id: 999"));

        mockMvc.perform(get("/api/conversations/999"))
            .andExpect(status().isNotFound());
    }

    @Test
    void createConversationIsCalledWhenNoConversationId() throws Exception {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setEmail("test@example.com");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");

        when(investorProfileRepository.findById(1L)).thenReturn(java.util.Optional.of(profile));
        when(conversationService.createConversation(anyLong(), any()))
            .thenAnswer(inv -> {
                Conversation c = new Conversation();
                c.setId(10L);
                c.setTitle("Investment Chat");
                c.setStatus("active");
                return c;
            });
        when(conversationService.getRecentMessages(anyLong(), eq(10))).thenReturn(List.of());
        when(conversationService.saveMessage(anyLong(), any(), any()))
            .thenAnswer(inv -> {
                com.smartinvest.entity.Message m = new com.smartinvest.entity.Message();
                m.setId(20L);
                return m;
            });
        when(orchestrator.chat(any(), any(), eq(1L))).thenReturn("Response");

        ChatRequest request = new ChatRequest();
        request.setMessage("Hello");
        request.setProfileId(1L);
        request.setConversationId(null);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        verify(conversationService).createConversation(eq(1L), any());
    }

    @Test
    void createConversationNotCalledWhenConversationIdProvided() throws Exception {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setEmail("test@example.com");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");

        when(investorProfileRepository.findById(1L)).thenReturn(java.util.Optional.of(profile));
        when(conversationService.getRecentMessages(anyLong(), eq(10))).thenReturn(List.of());
        when(conversationService.saveMessage(anyLong(), any(), any()))
            .thenAnswer(inv -> {
                com.smartinvest.entity.Message m = new com.smartinvest.entity.Message();
                m.setId(20L);
                return m;
            });
        when(orchestrator.chat(any(), any(), eq(1L))).thenReturn("Response");

        ChatRequest request = new ChatRequest();
        request.setMessage("Hello");
        request.setProfileId(1L);
        request.setConversationId(5L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk());

        verify(conversationService, never()).createConversation(anyLong(), any());
    }

    @Test
    void orchestratorErrorDoesNotExposeRawMessage() throws Exception {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setEmail("test@example.com");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");

        when(investorProfileRepository.findById(1L)).thenReturn(java.util.Optional.of(profile));
        when(conversationService.createConversation(anyLong(), any()))
            .thenAnswer(inv -> {
                Conversation c = new Conversation();
                c.setId(10L);
                c.setTitle("Investment Chat");
                c.setStatus("active");
                return c;
            });
        when(conversationService.getRecentMessages(anyLong(), eq(10))).thenReturn(List.of());
        when(conversationService.saveMessage(anyLong(), any(), any()))
            .thenAnswer(inv -> {
                com.smartinvest.entity.Message m = new com.smartinvest.entity.Message();
                m.setId(20L);
                return m;
            });
        when(orchestrator.chat(any(), any(), eq(1L))).thenReturn("I'm sorry, I encountered an error communicating with the AI provider. Please try again.");

        ChatRequest request = new ChatRequest();
        request.setMessage("Hello");
        request.setProfileId(1L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.response").value("I'm sorry, I encountered an error communicating with the AI provider. Please try again."));
    }

    @Test
    void corsAllowsVueDevOrigin() throws Exception {
        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Origin", "http://localhost:5173"))
            .andExpect(status().isBadRequest())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }

    @Test
    void chatPassesWindowedHistoryToOrchestratorAndKeepsCurrentMessageSeparate() throws Exception {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        when(investorProfileRepository.findById(1L)).thenReturn(java.util.Optional.of(profile));

        Message earlierUser = new Message();
        earlierUser.setId(1L);
        earlierUser.setSenderType("user");
        earlierUser.setContent("Earlier question");
        Message earlierAssistant = new Message();
        earlierAssistant.setId(2L);
        earlierAssistant.setSenderType("assistant");
        earlierAssistant.setContent("Earlier answer");
        when(conversationService.getRecentMessages(eq(10L), eq(10)))
            .thenReturn(List.of(earlierUser, earlierAssistant));
        when(orchestrator.chat(any(), any(), eq(1L))).thenReturn("New answer");
        when(conversationService.saveMessage(anyLong(), any(), any()))
            .thenAnswer(inv -> {
                Message m = new Message();
                m.setId(99L);
                return m;
            });

        ChatRequest request = new ChatRequest();
        request.setMessage("Current question");
        request.setProfileId(1L);
        request.setConversationId(10L);

        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(request)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.response").value("New answer"))
            .andExpect(jsonPath("$.conversationId").value(10));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<AiMessage>> historyCaptor = ArgumentCaptor.forClass(List.class);
        verify(orchestrator).chat(eq("Current question"), historyCaptor.capture(), eq(1L));
        assertThat(historyCaptor.getValue())
            .extracting(AiMessage::getContent)
            .containsExactly("Earlier question", "Earlier answer");
        assertThat(historyCaptor.getValue())
            .extracting(AiMessage::getRole)
            .containsExactly("user", "assistant");

        // The current user message is not part of the history above; it is
        // saved separately and passed to the orchestrator as its own argument.
        verify(conversationService).saveMessage(eq(10L), eq("user"), eq("Current question"));
        verify(conversationService).saveMessage(eq(10L), eq("assistant"), eq("New answer"));
        verify(conversationService, never()).getMessages(anyLong());
    }

    @Test
    void getConversationReturnsAllMessagesBeyondHistoryWindow() throws Exception {
        Conversation conversation = new Conversation();
        conversation.setId(1L);
        conversation.setTitle("Investment Chat");
        conversation.setStatus("active");
        when(conversationService.getConversation(1L)).thenReturn(conversation);

        List<Message> allMessages = new ArrayList<>();
        for (long id = 1; id <= 25; id++) {
            Message message = new Message();
            message.setId(id);
            message.setSenderType(id % 2 == 0 ? "assistant" : "user");
            message.setContent("Message " + id);
            message.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z").plusMinutes(id));
            allMessages.add(message);
        }
        when(conversationService.getMessages(1L)).thenReturn(allMessages);

        mockMvc.perform(get("/api/conversations/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.messages.length()").value(25))
            .andExpect(jsonPath("$.messages[0].content").value("Message 1"))
            .andExpect(jsonPath("$.messages[24].content").value("Message 25"));

        verify(conversationService).getMessages(1L);
        verify(conversationService, never()).getRecentMessages(anyLong(), anyInt());
    }

    @Test
    void corsRejectsArbitraryOrigin() throws Exception {
        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .header("Origin", "http://evil.example.com"))
            .andExpect(status().isForbidden())
            .andExpect(header().string("Access-Control-Allow-Origin", nullValue()));
    }
}
