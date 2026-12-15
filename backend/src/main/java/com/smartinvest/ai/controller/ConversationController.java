package com.smartinvest.ai.controller;

import com.smartinvest.ai.dto.ConversationDetail;
import com.smartinvest.ai.dto.MessageResponse;
import com.smartinvest.ai.service.ConversationService;
import com.smartinvest.entity.Conversation;
import com.smartinvest.entity.Message;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/conversations")
public class ConversationController {

    private final ConversationService conversationService;

    public ConversationController(ConversationService conversationService) {
        this.conversationService = conversationService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ConversationDetail> getConversation(@PathVariable Long id) {
        Conversation conversation = conversationService.getConversation(id);
        List<Message> messages = conversationService.getMessages(id);

        ConversationDetail detail = new ConversationDetail();
        detail.setId(conversation.getId());
        detail.setTitle(conversation.getTitle());
        detail.setStatus(conversation.getStatus());
        detail.setCreatedAt(conversation.getCreatedAt());
        detail.setUpdatedAt(conversation.getUpdatedAt());

        List<MessageResponse> messageResponses = messages.stream()
                .map(this::toMessageResponse)
                .collect(Collectors.toList());
        detail.setMessages(messageResponses);

        return ResponseEntity.ok(detail);
    }

    private MessageResponse toMessageResponse(Message message) {
        MessageResponse response = new MessageResponse();
        response.setId(message.getId());
        response.setSenderType(message.getSenderType());
        response.setContent(message.getContent());
        response.setCreatedAt(message.getCreatedAt());
        return response;
    }
}
