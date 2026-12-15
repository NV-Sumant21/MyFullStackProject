package com.smartinvest.ai.service;

import com.smartinvest.entity.Conversation;
import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.entity.Message;
import com.smartinvest.exception.InvestorProfileNotFoundException;
import com.smartinvest.repository.ConversationRepository;
import com.smartinvest.repository.InvestorProfileRepository;
import com.smartinvest.repository.MessageRepository;
import org.mockito.ArgumentCaptor;
import org.springframework.data.domain.Pageable;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ConversationServiceTest {

    @Mock
    private ConversationRepository conversationRepository;

    @Mock
    private MessageRepository messageRepository;

    @Mock
    private InvestorProfileRepository investorProfileRepository;

    @InjectMocks
    private ConversationService conversationService;

    @Test
    void createConversationReturnsSavedConversation() {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setEmail("test@example.com");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");

        when(investorProfileRepository.findById(1L)).thenReturn(Optional.of(profile));
        when(conversationRepository.save(any(Conversation.class))).thenAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        Conversation result = conversationService.createConversation(1L, "Test Chat");

        assertThat(result.getId()).isEqualTo(10L);
        assertThat(result.getTitle()).isEqualTo("Test Chat");
        assertThat(result.getStatus()).isEqualTo("active");
        verify(investorProfileRepository).findById(1L);
        verify(conversationRepository).save(any(Conversation.class));
    }

    @Test
    void createConversationThrowsWhenProfileNotFound() {
        when(investorProfileRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.createConversation(999L, "Test"))
            .isInstanceOf(InvestorProfileNotFoundException.class)
            .hasMessage("Investor profile not found with id: 999");
    }

    @Test
    void createConversationUsesDefaultTitleWhenBlank() {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setEmail("test@example.com");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");

        when(investorProfileRepository.findById(1L)).thenReturn(Optional.of(profile));
        when(conversationRepository.save(any(Conversation.class))).thenAnswer(inv -> {
            Conversation c = inv.getArgument(0);
            c.setId(10L);
            return c;
        });

        Conversation result = conversationService.createConversation(1L, "   ");

        assertThat(result.getTitle()).isEqualTo("Investment Chat");
    }

    @Test
    void getConversationReturnsConversation() {
        Conversation conversation = new Conversation();
        conversation.setId(1L);
        conversation.setTitle("Test Chat");

        when(conversationRepository.findById(1L)).thenReturn(Optional.of(conversation));

        Conversation result = conversationService.getConversation(1L);

        assertThat(result.getId()).isEqualTo(1L);
        assertThat(result.getTitle()).isEqualTo("Test Chat");
    }

    @Test
    void getConversationThrowsWhenNotFound() {
        when(conversationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.getConversation(999L))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Conversation not found with id: 999");
    }

    @Test
    void getMessagesReturnsOrderedMessages() {
        Message msg1 = new Message();
        msg1.setId(1L);
        msg1.setSenderType("user");
        msg1.setContent("Hello");

        Message msg2 = new Message();
        msg2.setId(2L);
        msg2.setSenderType("assistant");
        msg2.setContent("Hi there");

        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(1L))
            .thenReturn(List.of(msg1, msg2));

        List<Message> result = conversationService.getMessages(1L);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).getContent()).isEqualTo("Hello");
        assertThat(result.get(1).getContent()).isEqualTo("Hi there");
    }

    @Test
    void saveMessageSavesAndReturnsMessage() {
        Conversation conversation = new Conversation();
        conversation.setId(1L);

        when(conversationRepository.findById(1L)).thenReturn(Optional.of(conversation));
        when(messageRepository.save(any(Message.class))).thenAnswer(inv -> {
            Message m = inv.getArgument(0);
            m.setId(5L);
            m.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
            return m;
        });

        Message result = conversationService.saveMessage(1L, "user", "Hello");

        assertThat(result.getId()).isEqualTo(5L);
        assertThat(result.getSenderType()).isEqualTo("user");
        assertThat(result.getContent()).isEqualTo("Hello");
        verify(messageRepository).save(any(Message.class));
    }

    @Test
    void saveMessageThrowsWhenConversationNotFound() {
        when(conversationRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> conversationService.saveMessage(999L, "user", "Hello"))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Conversation not found with id: 999");
    }

    @Test
    void getConversationsByProfileReturnsList() {
        Conversation c1 = new Conversation();
        c1.setId(1L);
        Conversation c2 = new Conversation();
        c2.setId(2L);

        when(conversationRepository.findByInvestorProfileId(1L))
            .thenReturn(List.of(c1, c2));

        List<Conversation> result = conversationService.getConversationsByProfile(1L);

        assertThat(result).hasSize(2);
    }

    @Test
    void getRecentMessagesReturnsEmptyForEmptyHistory() {
        stubRecentMessages(List.of());

        List<Message> result = conversationService.getRecentMessages(1L, 20);

        assertThat(result).isEmpty();
        verify(messageRepository).findByConversationIdOrderByCreatedAtDescIdDesc(eq(1L), any(Pageable.class));
    }

    @Test
    void getRecentMessagesReturnsShortHistoryInChronologicalOrder() {
        stubRecentMessages(chronologicalMessages(2));

        List<Message> result = conversationService.getRecentMessages(1L, 20);

        assertThat(result).extracting(Message::getContent)
            .containsExactly("Message 1", "Message 2");
    }

    @Test
    void getRecentMessagesReturnsExactlyTwentyInChronologicalOrder() {
        stubRecentMessages(chronologicalMessages(20));

        List<Message> result = conversationService.getRecentMessages(1L, 20);

        assertThat(result).hasSize(20);
        assertThat(result).extracting(Message::getId).containsExactlyElementsOf(expectedIds(1, 20));
    }

    @Test
    void getRecentMessagesReturnsLatestTwentyForOverLimitHistory() {
        stubRecentMessages(chronologicalMessages(25));

        List<Message> result = conversationService.getRecentMessages(1L, 20);

        assertThat(result).hasSize(20);
        assertThat(result).extracting(Message::getId).containsExactlyElementsOf(expectedIds(6, 25));
    }

    @Test
    void getRecentMessagesUsesFirstPageWithRequestedLimit() {
        stubRecentMessages(chronologicalMessages(25));

        conversationService.getRecentMessages(1L, 20);

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);
        verify(messageRepository).findByConversationIdOrderByCreatedAtDescIdDesc(eq(1L), captor.capture());
        assertThat(captor.getValue().getPageNumber()).isEqualTo(0);
        assertThat(captor.getValue().getPageSize()).isEqualTo(20);
    }

    @Test
    void getRecentMessagesReturnsEmptyForNonPositiveLimitWithoutRepositoryCall() {
        assertThat(conversationService.getRecentMessages(1L, 0)).isEmpty();
        assertThat(conversationService.getRecentMessages(1L, -3)).isEmpty();

        verifyNoInteractions(messageRepository);
    }

    @Test
    void getMessagesStillReturnsFullHistory() {
        List<Message> all = chronologicalMessages(25);
        when(messageRepository.findByConversationIdOrderByCreatedAtAsc(1L)).thenReturn(all);

        List<Message> result = conversationService.getMessages(1L);

        assertThat(result).hasSize(25);
        assertThat(result).extracting(Message::getId).containsExactlyElementsOf(expectedIds(1, 25));
    }

    private Message message(long id) {
        Message message = new Message();
        message.setId(id);
        message.setSenderType(id % 2 == 0 ? "assistant" : "user");
        message.setContent("Message " + id);
        message.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z").plusMinutes(id));
        return message;
    }

    private List<Message> chronologicalMessages(int count) {
        List<Message> messages = new ArrayList<>();
        for (long id = 1; id <= count; id++) {
            messages.add(message(id));
        }
        return messages;
    }

    private List<Long> expectedIds(long fromInclusive, long toInclusive) {
        List<Long> ids = new ArrayList<>();
        for (long id = fromInclusive; id <= toInclusive; id++) {
            ids.add(id);
        }
        return ids;
    }

    @Test
    void getRecentMessagesOverCharBudgetDropsOldestFirstAndKeepsNewestChronological() {
        stubRecentMessages(List.of(
            sizedMessage(1, 2000), sizedMessage(2, 2000), sizedMessage(3, 2000), sizedMessage(4, 2000)));

        List<Message> result = conversationService.getRecentMessages(1L, 10);

        assertThat(result).extracting(Message::getId).containsExactly(3L, 4L);
    }

    @Test
    void getRecentMessagesKeepsHistoryAtExactlyCharBudget() {
        stubRecentMessages(List.of(
            sizedMessage(1, 2000), sizedMessage(2, 1000), sizedMessage(3, 1000)));

        List<Message> result = conversationService.getRecentMessages(1L, 10);

        assertThat(result).extracting(Message::getId).containsExactly(1L, 2L, 3L);
    }

    @Test
    void getRecentMessagesKeepsNewestTwoEvenWhenTheyExceedCharBudget() {
        stubRecentMessages(List.of(
            sizedMessage(1, 100), sizedMessage(2, 3000), sizedMessage(3, 3000)));

        List<Message> result = conversationService.getRecentMessages(1L, 10);

        assertThat(result).extracting(Message::getId).containsExactly(2L, 3L);
    }

    @Test
    void getRecentMessagesKeepsSingleOversizedNewestMessage() {
        stubRecentMessages(List.of(sizedMessage(1, 5000)));

        List<Message> result = conversationService.getRecentMessages(1L, 10);

        assertThat(result).extracting(Message::getId).containsExactly(1L);
        assertThat(result.get(0).getContent()).hasSize(5000);
    }

    private Message sizedMessage(long id, int contentLength) {
        Message message = message(id);
        char marker = (char) ('a' + (int) id - 1);
        message.setContent(String.valueOf(marker).repeat(contentLength));
        return message;
    }

    private void stubRecentMessages(List<Message> chronological) {
        when(messageRepository.findByConversationIdOrderByCreatedAtDescIdDesc(eq(1L), any(Pageable.class)))
            .thenAnswer(invocation -> {
                Pageable pageable = invocation.getArgument(1);
                List<Message> descending = new ArrayList<>(chronological);
                Collections.reverse(descending);
                int from = (int) pageable.getOffset();
                if (from >= descending.size()) {
                    return List.of();
                }
                int to = Math.min(from + pageable.getPageSize(), descending.size());
                return new ArrayList<>(descending.subList(from, to));
            });
    }
}
