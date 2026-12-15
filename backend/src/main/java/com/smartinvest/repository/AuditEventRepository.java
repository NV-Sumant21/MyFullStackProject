package com.smartinvest.repository;

import com.smartinvest.entity.AuditEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditEventRepository extends JpaRepository<AuditEvent, Long> {

    List<AuditEvent> findByActorId(Long actorId);

    List<AuditEvent> findByEntityTypeAndEntityId(String entityType, Long entityId);
}
