package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.dto.OpportunityResponse;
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
class GetOpportunityByCodeToolTest {

    @Mock
    private OpportunityService opportunityService;

    @InjectMocks
    private GetOpportunityByCodeTool tool;

    @Test
    void getNameReturnsCorrectName() {
        assertThat(tool.getName()).isEqualTo("getOpportunityByCode");
    }

    @Test
    void getDefinitionReturnsFunctionType() {
        AiToolDefinition definition = tool.getDefinition();

        assertThat(definition.getType()).isEqualTo("function");
        assertThat(definition.getFunction().getName()).isEqualTo("getOpportunityByCode");
    }

    @Test
    void executeThrowsForNullArguments() {
        assertThatThrownBy(() -> tool.execute(null))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Arguments must not be null");
    }

    @Test
    void executeThrowsForMissingCode() {
        assertThatThrownBy(() -> tool.execute(Map.of()))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Required argument 'code' is missing");
    }

    @Test
    void executeThrowsForBlankCode() {
        assertThatThrownBy(() -> tool.execute(Map.of("code", "   ")))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'code' must not be blank");
    }

    @Test
    void executeReturnsOpportunityDetails() {
        OpportunityResponse opp = new OpportunityResponse(
            1L, "OPP-101", "Test Fund", "Description",
            new BigDecimal("25000.00"), 40, "9-11", "Low", 24,
            "Exit conditions", "active",
            OffsetDateTime.parse("2026-01-01T00:00:00Z"),
            OffsetDateTime.parse("2026-01-01T00:00:00Z")
        );

        when(opportunityService.getOpportunityByCode("OPP-101")).thenReturn(opp);

        Map<String, Object> result = tool.execute(Map.of("code", "OPP-101"));

        assertThat(result.get("code")).isEqualTo("OPP-101");
        assertThat(result.get("name")).isEqualTo("Test Fund");
        assertThat(((BigDecimal) result.get("unitPrice"))).isEqualByComparingTo(new BigDecimal("25000.00"));
        assertThat(result.get("riskLevel")).isEqualTo("Low");
        assertThat(result.get("lockInMonths")).isEqualTo(24);
    }

    @Test
    void executeThrowsForUnknownOpportunity() {
        when(opportunityService.getOpportunityByCode("OPP-999"))
            .thenThrow(new OpportunityNotFoundException("Opportunity not found with code: OPP-999"));

        assertThatThrownBy(() -> tool.execute(Map.of("code", "OPP-999")))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Opportunity not found with code: OPP-999");
    }
}
