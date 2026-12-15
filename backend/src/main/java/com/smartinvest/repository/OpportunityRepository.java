package com.smartinvest.repository;

import com.smartinvest.entity.Opportunity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface OpportunityRepository extends JpaRepository<Opportunity, Long> {

    Optional<Opportunity> findByCode(String code);

    boolean existsByCode(String code);

    List<Opportunity> findByStatusOrderByCode(String status);
}
