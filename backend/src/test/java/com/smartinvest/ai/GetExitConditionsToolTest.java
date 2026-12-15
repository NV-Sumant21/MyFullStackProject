package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.entity.Opportunity;
import com.smartinvest.exception.OpportunityNotFoundException;
import com.smartinvest.service.OpportunityService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetExitConditionsToolTest {

    @Mock
    private OpportunityService opportunityService;

    @InjectMocks
    private GetExitConditionsTool tool;

    @Test
    void getNameReturnsCorrectName() {
        assertThat(tool.getName()).isEqualTo("getExitConditions");
    }

    @Test
    void getDefinitionReturnsFunctionType() {
        AiToolDefinition definition = tool.getDefinition();

        assertThat(definition.getType()).isEqualTo("function");
        assertThat(definition.getFunction().getName()).isEqualTo("getExitConditions");
    }

    @Test
    void executeThrowsForNullArguments() {
        assertThatThrownBy(() -> tool.execute(null))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Arguments must not be null");
    }

    @Test
    void executeThrowsForMissingOpportunityCode() {
        assertThatThrownBy(() -> tool.execute(Map.of()))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Required argument 'opportunityCode' is missing");
    }

    @Test
    void executeThrowsForBlankOpportunityCode() {
        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "   ")))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'opportunityCode' must not be blank");
    }

    @Test
    void executeReturnsExitConditions() {
        Opportunity opportunity = new Opportunity();
        opportunity.setId(1L);
        opportunity.setCode("OPP-101");
        opportunity.setName("Test Fund");
        opportunity.setDescription("Description");
        opportunity.setUnitPrice(new BigDecimal("25000.00"));
        opportunity.setUnitsLeft(40);
        opportunity.setExpectedReturnPercent("9-11");
        opportunity.setRiskLevel("Low");
        opportunity.setLockInMonths(24);
        opportunity.setExitConditions("Can exit after 24 months with 2% fee");
        opportunity.setStatus("active");
        opportunity.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        opportunity.setUpdatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));

        when(opportunityService.getOpportunityEntityByCode("OPP-101")).thenReturn(opportunity);

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101"));

        assertThat(result.get("opportunityCode")).isEqualTo("OPP-101");
        assertThat(result.get("exitConditions")).isEqualTo("Can exit after 24 months with 2% fee");
        assertThat(result.get("lockInMonths")).isEqualTo(24);
        assertThat(result).doesNotContainKey("unavailableFields");
    }

    @Test
    void executeReportsNullLockInMonthsAsUnavailable() {
        when(opportunityService.getOpportunityEntityByCode("OPP-101"))
            .thenReturn(opportunity(null, "Can exit after 24 months with 2% fee"));

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101"));

        assertThat(result).containsKey("lockInMonths");
        assertThat(result.get("lockInMonths")).isNull();
        assertThat(result.get("exitConditions")).isEqualTo("Can exit after 24 months with 2% fee");
        assertThat(result.get("unavailableFields")).isEqualTo(java.util.List.of("lockInMonths"));
    }

    @Test
    void executeReportsNullExitConditionsAsUnavailable() {
        when(opportunityService.getOpportunityEntityByCode("OPP-101"))
            .thenReturn(opportunity(24, null));

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101"));

        assertThat(result).containsKey("exitConditions");
        assertThat(result.get("exitConditions")).isNull();
        assertThat(result.get("lockInMonths")).isEqualTo(24);
        assertThat(result.get("unavailableFields")).isEqualTo(java.util.List.of("exitConditions"));
    }

    @Test
    void executeReportsBlankExitConditionsAsUnavailable() {
        when(opportunityService.getOpportunityEntityByCode("OPP-101"))
            .thenReturn(opportunity(24, "   "));

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101"));

        assertThat(result.get("unavailableFields")).isEqualTo(java.util.List.of("exitConditions"));
    }

    @Test
    void executeReportsAllMissingFieldsAsUnavailable() {
        when(opportunityService.getOpportunityEntityByCode("OPP-101"))
            .thenReturn(opportunity(null, null));

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101"));

        assertThat(result.get("unavailableFields"))
            .isEqualTo(java.util.List.of("exitConditions", "lockInMonths"));
    }

    private Opportunity opportunity(Integer lockInMonths, String exitConditions) {
        Opportunity opportunity = new Opportunity();
        opportunity.setId(1L);
        opportunity.setCode("OPP-101");
        opportunity.setName("Test Fund");
        opportunity.setDescription("Description");
        opportunity.setUnitPrice(new BigDecimal("25000.00"));
        opportunity.setUnitsLeft(40);
        opportunity.setExpectedReturnPercent("9-11");
        opportunity.setRiskLevel("Low");
        opportunity.setLockInMonths(lockInMonths);
        opportunity.setExitConditions(exitConditions);
        opportunity.setStatus("active");
        opportunity.setCreatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        opportunity.setUpdatedAt(OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        return opportunity;
    }

    @Test
    void executeThrowsForUnknownOpportunity() {
        when(opportunityService.getOpportunityEntityByCode("OPP-999"))
            .thenThrow(new OpportunityNotFoundException("Opportunity not found with code: OPP-999"));

        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-999")))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Opportunity not found with code: OPP-999");
    }
}
