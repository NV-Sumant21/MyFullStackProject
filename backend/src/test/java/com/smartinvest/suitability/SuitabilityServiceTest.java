package com.smartinvest.suitability;

import com.smartinvest.entity.InvestorProfile;
import com.smartinvest.entity.Opportunity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SuitabilityServiceTest {

    private final SuitabilityService service = new SuitabilityService();

    private InvestorProfile profile(String riskTolerance, String investmentHorizon) {
        InvestorProfile profile = new InvestorProfile();
        profile.setId(1L);
        profile.setName("Test Investor");
        profile.setEmail("test@example.com");
        profile.setRiskTolerance(riskTolerance);
        profile.setInvestmentHorizon(investmentHorizon);
        return profile;
    }

    private Opportunity opportunity(String code, String riskLevel, Integer lockInMonths) {
        Opportunity opportunity = new Opportunity();
        opportunity.setId(1L);
        opportunity.setCode(code);
        opportunity.setName("Test Opportunity");
        opportunity.setDescription("Test description");
        opportunity.setUnitPrice(new BigDecimal("10000.00"));
        opportunity.setUnitsLeft(10);
        opportunity.setExpectedReturnPercent("9-11");
        opportunity.setRiskLevel(riskLevel);
        opportunity.setLockInMonths(lockInMonths);
        opportunity.setExitConditions("Exit after lock-in");
        opportunity.setStatus("active");
        opportunity.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        opportunity.setUpdatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        return opportunity;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> getAssessment(Map<String, Object> result, String code) {
        return (Map<String, Object>) result.get(code);
    }

    @SuppressWarnings("unchecked")
    private List<String> getList(Map<String, Object> assessment, String key) {
        return (List<String>) assessment.get(key);
    }

    @Test
    void assessSuitabilityReturnsMatchesForMatchingRisk() {
        InvestorProfile profile = profile("Low", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        assertThat(result).containsKey("OPP-101");
        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "matches"))
            .contains("riskTolerance: low matches low");
        assertThat(getList(assessment, "conflicts")).isEmpty();
    }

    @Test
    void assessSuitabilityReturnsConflictsForDifferentRisk() {
        InvestorProfile profile = profile("Low", "Short-term");
        Opportunity opportunity = opportunity("OPP-101", "High", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "conflicts"))
            .contains("riskTolerance: low conflicts with high");
        assertThat(getList(assessment, "matches")).isEmpty();
    }

    @Test
    void assessSuitabilityHandlesUnknownRiskWhenProfileRiskBlank() {
        InvestorProfile profile = profile(null, "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("riskTolerance: not specified in profile");
    }

    @Test
    void assessSuitabilityHandlesUnknownRiskWhenOpportunityRiskBlank() {
        InvestorProfile profile = profile("Low", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", null, 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("riskTolerance: not specified in opportunity");
    }

    @Test
    void assessSuitabilityHandlesUnknownRiskWhenUnrecognizedValue() {
        InvestorProfile profile = profile("Extreme", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("riskTolerance: unrecognized value(s)");
    }

    @Test
    void assessSuitabilityLongTermMatchesLockInGreaterThanOrEqual36Months() {
        InvestorProfile profile = profile("Low", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 36);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "matches"))
            .contains("investmentHorizon: Long-term matches lock-in 36 months (>= 36)");
    }

    @Test
    void assessSuitabilityLongTermConflictsWithLockInLessThan36Months() {
        InvestorProfile profile = profile("Low", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 24);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "conflicts"))
            .contains("investmentHorizon: Long-term conflicts with lock-in 24 months (< 36)");
    }

    @Test
    void assessSuitabilityShortTermHorizonReturnsUnknown() {
        InvestorProfile profile = profile("Low", "Short-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("investmentHorizon: suitability for 'short-term' horizon not defined (only Long-term has explicit threshold)");
    }

    @Test
    void assessSuitabilityMediumTermHorizonReturnsUnknown() {
        InvestorProfile profile = profile("Low", "Medium-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("investmentHorizon: suitability for 'medium-term' horizon not defined (only Long-term has explicit threshold)");
    }

    @Test
    void assessSuitabilityHandlesUnknownHorizonWhenProfileHorizonBlank() {
        InvestorProfile profile = profile("Low", null);
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("investmentHorizon: not specified in profile");
    }

    @Test
    void assessSuitabilityHandlesUnknownHorizonWhenLockInNull() {
        InvestorProfile profile = profile("Low", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", null);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("investmentHorizon: lock-in period not specified in opportunity");
    }

    @Test
    void assessSuitabilityBudgetAlwaysUnknown() {
        InvestorProfile profile = profile("Low", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("budget: budget information not available in profile");
    }

    @Test
    void assessSuitabilityLiquidityAlwaysUnknown() {
        InvestorProfile profile = profile("Low", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "Low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "unknowns"))
            .contains("liquidity: liquidity need information not available in profile");
    }

    @Test
    void assessSuitabilityHandlesMultipleOpportunities() {
        InvestorProfile profile = profile("Medium", "Long-term");
        Opportunity opp1 = opportunity("OPP-101", "Medium", 48);
        Opportunity opp2 = opportunity("OPP-102", "High", 12);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opp1, opp2));

        assertThat(result).hasSize(2);
        assertThat(result).containsKeys("OPP-101", "OPP-102");

        Map<String, Object> assessment1 = getAssessment(result, "OPP-101");
        assertThat(getList(assessment1, "matches")).contains("riskTolerance: medium matches medium");

        Map<String, Object> assessment2 = getAssessment(result, "OPP-102");
        assertThat(getList(assessment2, "conflicts")).contains("riskTolerance: medium conflicts with high");
    }

    @Test
    void assessSuitabilityEmptyOpportunitiesReturnsEmptyMap() {
        InvestorProfile profile = profile("Low", "Long-term");

        Map<String, Object> result = service.assessSuitability(profile, List.of());

        assertThat(result).isEmpty();
    }

    @Test
    void assessSuitabilityRiskCaseInsensitive() {
        InvestorProfile profile = profile("LOW", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", "low", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "matches")).contains("riskTolerance: low matches low");
    }

    @Test
    void assessSuitabilityRiskWhitespaceTrimmed() {
        InvestorProfile profile = profile("  Low  ", "Long-term");
        Opportunity opportunity = opportunity("OPP-101", " Low ", 48);

        Map<String, Object> result = service.assessSuitability(profile, List.of(opportunity));

        Map<String, Object> assessment = getAssessment(result, "OPP-101");
        assertThat(getList(assessment, "matches")).contains("riskTolerance: low matches low");
    }
}
