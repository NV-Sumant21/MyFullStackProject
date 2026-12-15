package com.smartinvest.repository;

import com.smartinvest.entity.Conversation;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    List<Conversation> findByInvestorProfileId(Long investorProfileId);
}
