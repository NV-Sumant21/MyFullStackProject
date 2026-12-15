package com.smartinvest.ai.controller;

import com.smartinvest.ai.dto.ChatRequest;
import com.smartinvest.ai.dto.ChatResponse;
import com.smartinvest.ai.orchestration.AgentOrchestrator;
import com.smartinvest.ai.service.ConversationService;
import com.smartinvest.ai.dto.AiMessage;
import com.smartinvest.entity.Conversation;
import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.entity.Message;
import com.smartinvest.exception.InvestorProfileNotFoundException;
import com.smartinvest.repository.InvestorProfileRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/agent")
public class AgentController {

    // Only the most recent messages are sent to the AI as history; the full
    // persisted history remains available via GET /api/conversations/{id}.
    private static final int HISTORY_LIMIT = 10;

    private final AgentOrchestrator orchestrator;
    private final ConversationService conversationService;
    private final InvestorProfileRepository investorProfileRepository;
    private final ObjectMapper objectMapper;

    public AgentController(AgentOrchestrator orchestrator,
                           ConversationService conversationService,
                           InvestorProfileRepository investorProfileRepository,
                           ObjectMapper objectMapper) {
        this.orchestrator = orchestrator;
        this.conversationService = conversationService;
        this.investorProfileRepository = investorProfileRepository;
        this.objectMapper = objectMapper;
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        if (request.getProfileId() == null) {
            return ResponseEntity.badRequest().build();
        }

        InvestorProfile profile = investorProfileRepository.findById(request.getProfileId())
                .orElseThrow(() -> new InvestorProfileNotFoundException(
                        "Investor profile not found with id: " + request.getProfileId()));

        Long conversationId;
        if (request.getConversationId() != null) {
            conversationId = request.getConversationId();
        } else {
            Conversation conversation = conversationService.createConversation(request.getProfileId(), "Investment Chat");
            conversationId = conversation.getId();
        }

        List<Message> history = conversationService.getRecentMessages(conversationId, HISTORY_LIMIT);
        List<AiMessage> aiHistory = history.stream()
                .map(this::toAiMessage)
                .collect(Collectors.toList());

        conversationService.saveMessage(conversationId, "user", request.getMessage());

        // Pass the validated request context profileId (the profile above was
        // loaded by this id) so profile-scoped tools cannot be redirected to
        // another profile by values supplied in user messages or history.
        String response = orchestrator.chat(request.getMessage(), aiHistory, request.getProfileId());

        Message assistantMessage = conversationService.saveMessage(conversationId, "assistant", response);

        ChatResponse chatResponse = new ChatResponse();
        chatResponse.setResponse(response);
        chatResponse.setConversationId(conversationId);
        chatResponse.setMessageId(assistantMessage.getId());

        return ResponseEntity.ok(chatResponse);
    }

    private AiMessage toAiMessage(Message message) {
        AiMessage aiMessage = new AiMessage();
        aiMessage.setRole("user".equals(message.getSenderType()) ? "user" : "assistant");
        aiMessage.setContent(message.getContent());
        return aiMessage;
    }
}
