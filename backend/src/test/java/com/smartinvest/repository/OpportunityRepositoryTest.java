package com.smartinvest.repository;

import com.smartinvest.AbstractIntegrationTest;
import com.smartinvest.entity.Opportunity;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@Transactional
class OpportunityRepositoryTest extends AbstractIntegrationTest {

    @Autowired
    private OpportunityRepository opportunityRepository;

    @Test
    void findByCodeReturnsExistingOpportunity() {
        Opportunity opportunity = new Opportunity();
        opportunity.setCode("TEST-REPO-001");
        opportunity.setName("Test Opportunity");
        opportunity.setDescription("Test description");
        opportunity.setUnitPrice(new BigDecimal("1000.00"));
        opportunity.setUnitsLeft(10);
        opportunity.setExpectedReturnPercent("5-10");
        opportunity.setRiskLevel("Low");
        opportunity.setLockInMonths(12);
        opportunity.setExitConditions("Test exit conditions");
        opportunity.setStatus("active");
        opportunityRepository.save(opportunity);

        Optional<Opportunity> found = opportunityRepository.findByCode("TEST-REPO-001");

        assertThat(found).isPresent();
        assertThat(found.get().getCode()).isEqualTo("TEST-REPO-001");
        assertThat(found.get().getName()).isEqualTo("Test Opportunity");
    }

    @Test
    void findByCodeReturnsEmptyForUnknownCode() {
        Optional<Opportunity> found = opportunityRepository.findByCode("NONEXISTENT-REPO");

        assertThat(found).isEmpty();
    }

    @Test
    void existsByCodeReturnsTrueForExistingCode() {
        Opportunity opportunity = new Opportunity();
        opportunity.setCode("TEST-REPO-002");
        opportunity.setName("Test Opportunity 2");
        opportunity.setUnitPrice(new BigDecimal("2000.00"));
        opportunity.setUnitsLeft(5);
        opportunity.setExpectedReturnPercent("8-12");
        opportunity.setRiskLevel("Medium");
        opportunity.setLockInMonths(24);
        opportunity.setExitConditions("Test exit");
        opportunity.setStatus("active");
        opportunityRepository.save(opportunity);

        boolean exists = opportunityRepository.existsByCode("TEST-REPO-002");

        assertThat(exists).isTrue();
    }

    @Test
    void existsByCodeReturnsFalseForUnknownCode() {
        boolean exists = opportunityRepository.existsByCode("NONEXISTENT-REPO-002");

        assertThat(exists).isFalse();
    }

    @Test
    void findByStatusOrderByCodeReturnsOnlyRequestedStatus() {
        Opportunity inactive1 = new Opportunity();
        inactive1.setCode("TEST-REPO-INACTIVE-A");
        inactive1.setName("Inactive A");
        inactive1.setUnitPrice(new BigDecimal("1000.00"));
        inactive1.setUnitsLeft(10);
        inactive1.setExpectedReturnPercent("5-10");
        inactive1.setRiskLevel("Low");
        inactive1.setLockInMonths(12);
        inactive1.setExitConditions("Test exit");
        inactive1.setStatus("inactive");

        Opportunity inactive2 = new Opportunity();
        inactive2.setCode("TEST-REPO-INACTIVE-B");
        inactive2.setName("Inactive B");
        inactive2.setUnitPrice(new BigDecimal("2000.00"));
        inactive2.setUnitsLeft(5);
        inactive2.setExpectedReturnPercent("8-12");
        inactive2.setRiskLevel("Medium");
        inactive2.setLockInMonths(24);
        inactive2.setExitConditions("Test exit");
        inactive2.setStatus("inactive");

        Opportunity active = new Opportunity();
        active.setCode("TEST-REPO-ACTIVE-1");
        active.setName("Active 1");
        active.setUnitPrice(new BigDecimal("3000.00"));
        active.setUnitsLeft(3);
        active.setExpectedReturnPercent("3-5");
        active.setRiskLevel("High");
        active.setLockInMonths(6);
        active.setExitConditions("Test exit");
        active.setStatus("active");

        opportunityRepository.save(inactive1);
        opportunityRepository.save(inactive2);
        opportunityRepository.save(active);

        List<Opportunity> results = opportunityRepository.findByStatusOrderByCode("inactive");

        assertThat(results).hasSize(2);
        assertThat(results.get(0).getCode()).isEqualTo("TEST-REPO-INACTIVE-A");
        assertThat(results.get(1).getCode()).isEqualTo("TEST-REPO-INACTIVE-B");
    }
}
