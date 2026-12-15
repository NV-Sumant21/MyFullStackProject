package com.smartinvest.ai.service;

import com.smartinvest.entity.Conversation;
import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.entity.Message;
import com.smartinvest.exception.InvestorProfileNotFoundException;
import com.smartinvest.repository.ConversationRepository;
import com.smartinvest.repository.InvestorProfileRepository;
import com.smartinvest.repository.MessageRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ConversationService {

    // Character budget for the AI history window: the newest messages are
    // kept first (oldest dropped first) until adding another would exceed
    // this budget, except the newest MIN_RETAINED_MESSAGES are always kept
    // verbatim even if they alone exceed it. Message content is never
    // truncated and persisted messages are unaffected.
    private static final int HISTORY_CHAR_BUDGET = 4000;
    private static final int MIN_RETAINED_MESSAGES = 2;

    private final ConversationRepository conversationRepository;
    private final MessageRepository messageRepository;
    private final InvestorProfileRepository investorProfileRepository;

    public ConversationService(ConversationRepository conversationRepository,
                               MessageRepository messageRepository,
                               InvestorProfileRepository investorProfileRepository) {
        this.conversationRepository = conversationRepository;
        this.messageRepository = messageRepository;
        this.investorProfileRepository = investorProfileRepository;
    }

    @Transactional
    public Conversation createConversation(Long investorProfileId, String title) {
        InvestorProfile profile = investorProfileRepository.findById(investorProfileId)
                .orElseThrow(() -> new InvestorProfileNotFoundException(
                        "Investor profile not found with id: " + investorProfileId));

        Conversation conversation = new Conversation();
        conversation.setInvestorProfile(profile);
        conversation.setTitle(title != null && !title.trim().isEmpty() ? title : "Investment Chat");
        conversation.setStatus("active");
        return conversationRepository.save(conversation);
    }

    @Transactional(readOnly = true)
    public Conversation getConversation(Long id) {
        return conversationRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Conversation not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Message> getMessages(Long conversationId) {
        return messageRepository.findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    /**
     * Returns only the most recent {@code limit} messages of a conversation
     * in chronological order, for use as AI conversation history. Persisted
     * messages are never deleted or modified; {@link #getMessages(Long)}
     * continues to return the full history. A non-positive limit returns an
     * empty list without querying the repository.
     */
    @Transactional(readOnly = true)
    public List<Message> getRecentMessages(Long conversationId, int limit) {
        if (limit <= 0) {
            return List.of();
        }
        List<Message> latestFirst = messageRepository.findByConversationIdOrderByCreatedAtDescIdDesc(
            conversationId, PageRequest.of(0, limit));

        List<Message> retainedNewestFirst = new ArrayList<>();
        int retainedChars = 0;
        for (Message message : latestFirst) {
            int contentLength = message.getContent() == null ? 0 : message.getContent().length();
            if (retainedNewestFirst.size() >= MIN_RETAINED_MESSAGES
                && retainedChars + contentLength > HISTORY_CHAR_BUDGET) {
                break;
            }
            retainedNewestFirst.add(message);
            retainedChars += contentLength;
        }
        Collections.reverse(retainedNewestFirst);
        return retainedNewestFirst;
    }

    @Transactional
    public Message saveMessage(Long conversationId, String senderType, String content) {
        Conversation conversation = getConversation(conversationId);
        Message message = new Message();
        message.setConversation(conversation);
        message.setSenderType(senderType);
        message.setContent(content);
        return messageRepository.save(message);
    }

    @Transactional(readOnly = true)
    public List<Conversation> getConversationsByProfile(Long investorProfileId) {
        return conversationRepository.findByInvestorProfileId(investorProfileId);
    }
}
