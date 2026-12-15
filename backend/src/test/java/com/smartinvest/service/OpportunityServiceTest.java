package com.smartinvest.service;

import com.smartinvest.dto.CompareOpportunitiesRequest;
import com.smartinvest.dto.CompareOpportunitiesResponse;
import com.smartinvest.dto.OpportunityResponse;
import com.smartinvest.entity.Opportunity;
import com.smartinvest.exception.OpportunityNotFoundException;
import com.smartinvest.repository.OpportunityRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpportunityServiceTest {

    @Mock
    private OpportunityRepository opportunityRepository;

    @InjectMocks
    private OpportunityService opportunityService;

    private Opportunity opportunity(String code, String status) {
        Opportunity opportunity = new Opportunity();
        opportunity.setId(1L);
        opportunity.setCode(code);
        opportunity.setName("Test Opportunity");
        opportunity.setDescription("Test description");
        opportunity.setUnitPrice(new BigDecimal("25000.00"));
        opportunity.setUnitsLeft(40);
        opportunity.setExpectedReturnPercent("9-11");
        opportunity.setRiskLevel("Low");
        opportunity.setLockInMonths(24);
        opportunity.setExitConditions("Test exit conditions");
        opportunity.setStatus(status);
        opportunity.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        opportunity.setUpdatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        return opportunity;
    }

    @Test
    void listActiveOpportunitiesReturnsOnlyActiveOpportunities() {
        Opportunity active = opportunity("OPP-101", "active");

        when(opportunityRepository.findByStatusOrderByCode("active"))
            .thenReturn(List.of(active));

        List<OpportunityResponse> result = opportunityService.listActiveOpportunities();

        assertThat(result).hasSize(1);
        assertThat(result.get(0).code()).isEqualTo("OPP-101");
        assertThat(result.get(0).status()).isEqualTo("active");
    }

    @Test
    void getOpportunityByCodeReturnsMappedOpportunity() {
        Opportunity opportunity = opportunity("OPP-101", "active");

        when(opportunityRepository.findByCode("OPP-101")).thenReturn(Optional.of(opportunity));

        OpportunityResponse result = opportunityService.getOpportunityByCode("OPP-101");

        assertThat(result.id()).isEqualTo(1L);
        assertThat(result.code()).isEqualTo("OPP-101");
        assertThat(result.name()).isEqualTo("Test Opportunity");
        assertThat(result.unitPrice()).isEqualByComparingTo("25000.00");
        assertThat(result.expectedReturnPercent()).isEqualTo("9-11");
        assertThat(result.riskLevel()).isEqualTo("Low");
        assertThat(result.lockInMonths()).isEqualTo(24);
        assertThat(result.exitConditions()).isEqualTo("Test exit conditions");
        assertThat(result.status()).isEqualTo("active");
    }

    @Test
    void getOpportunityByCodeThrowsForUnknownCode() {
        when(opportunityRepository.findByCode("OPP-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> opportunityService.getOpportunityByCode("OPP-999"))
            .isInstanceOf(OpportunityNotFoundException.class)
            .hasMessage("Opportunity not found with code: OPP-999");
    }

    @Test
    void compareOpportunitiesPreservesInputOrder() {
        Opportunity first = opportunity("OPP-102", "active");
        Opportunity second = opportunity("OPP-101", "active");

        when(opportunityRepository.findByCode("OPP-102")).thenReturn(Optional.of(first));
        when(opportunityRepository.findByCode("OPP-101")).thenReturn(Optional.of(second));

        CompareOpportunitiesResponse response =
            opportunityService.compareOpportunities(
                new CompareOpportunitiesRequest(List.of("OPP-102", "OPP-101"))
            );

        assertThat(response.opportunities())
            .extracting(OpportunityResponse::code)
            .containsExactly("OPP-102", "OPP-101");
    }

    @Test
    void compareOpportunitiesThrowsWithAllUnknownCodes() {
        Opportunity opportunity = opportunity("OPP-101", "active");

        when(opportunityRepository.findByCode("OPP-101")).thenReturn(Optional.of(opportunity));
        when(opportunityRepository.findByCode("OPP-998")).thenReturn(Optional.empty());
        when(opportunityRepository.findByCode("OPP-999")).thenReturn(Optional.empty());

        assertThatThrownBy(() ->
            opportunityService.compareOpportunities(
                new CompareOpportunitiesRequest(List.of("OPP-101", "OPP-998", "OPP-999"))
            )
        )
            .isInstanceOf(OpportunityNotFoundException.class)
            .hasMessage("Opportunities not found with codes: OPP-998, OPP-999");
    }

    @Test
    void compareOpportunitiesThrowsWhenRequestIsNull() {
        assertThatThrownBy(() -> opportunityService.compareOpportunities(null))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("CompareOpportunitiesRequest must not be null");
    }

    @Test
    void compareOpportunitiesThrowsWhenCodesIsNull() {
        assertThatThrownBy(() -> opportunityService.compareOpportunities(new CompareOpportunitiesRequest(null)))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessage("Opportunity codes must not be null");
    }
}
