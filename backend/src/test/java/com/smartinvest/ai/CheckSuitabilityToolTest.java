package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.dto.InvestorProfileSummary;
import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.entity.Opportunity;
import com.smartinvest.exception.InvestorProfileNotFoundException;
import com.smartinvest.exception.OpportunityNotFoundException;
import com.smartinvest.service.InvestorProfileService;
import com.smartinvest.service.OpportunityService;
import com.smartinvest.suitability.SuitabilityService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CheckSuitabilityToolTest {

    @Mock
    private InvestorProfileService investorProfileService;

    @Mock
    private OpportunityService opportunityService;

    @Mock
    private SuitabilityService suitabilityService;

    @InjectMocks
    private CheckSuitabilityTool tool;

    @Test
    void getNameReturnsCorrectName() {
        assertThat(tool.getName()).isEqualTo("checkSuitability");
    }

    @Test
    void getDefinitionReturnsFunctionType() {
        AiToolDefinition definition = tool.getDefinition();

        assertThat(definition.getType()).isEqualTo("function");
        assertThat(definition.getFunction().getName()).isEqualTo("checkSuitability");
    }

    @Test
    void executeThrowsForNullArguments() {
        assertThatThrownBy(() -> tool.execute(null))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Arguments must not be null");
    }

    @Test
    void executeThrowsForMissingProfileId() {
        assertThatThrownBy(() -> tool.execute(Map.of()))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Required argument 'profileId' is missing");
    }

    @Test
    void executeThrowsForNonPositiveProfileId() {
        assertThatThrownBy(() -> tool.execute(Map.of("profileId", 0L)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'profileId' must be a positive integer");
    }

    @Test
    void executeReturnsSuitabilityAssessment() {
        InvestorProfileSummary summary = new InvestorProfileSummary(1L, "Test Investor", "Medium", "Long-term");
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setRiskTolerance("Medium");
        profile.setInvestmentHorizon("Long-term");

        Opportunity opportunity = new Opportunity();
        opportunity.setId(1L);
        opportunity.setCode("OPP-101");
        opportunity.setName("Test Fund");
        opportunity.setDescription("Description");
        opportunity.setUnitPrice(new BigDecimal("25000.00"));
        opportunity.setUnitsLeft(40);
        opportunity.setExpectedReturnPercent("9-11");
        opportunity.setRiskLevel("Medium");
        opportunity.setLockInMonths(48);
        opportunity.setExitConditions("Exit after lock-in");
        opportunity.setStatus("active");
        opportunity.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        opportunity.setUpdatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));

        when(investorProfileService.getInvestorProfileById(1L)).thenReturn(summary);
        when(opportunityService.getActiveOpportunityEntities()).thenReturn(List.of(opportunity));

        Map<String, Object> assessment = Map.of("matches", List.of("risk match"), "conflicts", List.of(), "unknowns", List.of("budget unknown"));
        when(suitabilityService.assessSuitability(any(), any())).thenReturn(Map.of("OPP-101", assessment));

        Map<String, Object> result = tool.execute(Map.of("profileId", 1L));

        assertThat(result.get("profileId")).isEqualTo(1L);
        assertThat(result.get("suitability")).isEqualTo(Map.of("OPP-101", assessment));
    }

    @Test
    void executeThrowsForUnknownProfile() {
        when(investorProfileService.getInvestorProfileById(999L))
            .thenThrow(new InvestorProfileNotFoundException("Investor profile not found with id: 999"));

        assertThatThrownBy(() -> tool.execute(Map.of("profileId", 999L)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Investor profile not found with id: 999");
    }

    @Test
    void executeThrowsForUnknownOpportunity() {
        InvestorProfileSummary summary = new InvestorProfileSummary(1L, "Test Investor", "Medium", "Long-term");

        when(investorProfileService.getInvestorProfileById(1L)).thenReturn(summary);
        when(opportunityService.getOpportunityEntityByCode("OPP-999"))
            .thenThrow(new OpportunityNotFoundException("Opportunity not found with code: OPP-999"));

        assertThatThrownBy(() -> tool.execute(Map.of("profileId", 1L, "opportunityCode", "OPP-999")))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Opportunity not found with code: OPP-999");
    }
}
