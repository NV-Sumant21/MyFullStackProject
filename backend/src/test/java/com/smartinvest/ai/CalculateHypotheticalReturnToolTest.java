package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.calculation.CalculationService;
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
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CalculateHypotheticalReturnToolTest {

    @Mock
    private OpportunityService opportunityService;

    @Mock
    private CalculationService calculationService;

    @InjectMocks
    private CalculateHypotheticalReturnTool tool;

    @Test
    void getNameReturnsCorrectName() {
        assertThat(tool.getName()).isEqualTo("calculateHypotheticalReturn");
    }

    @Test
    void getDefinitionReturnsFunctionType() {
        AiToolDefinition definition = tool.getDefinition();

        assertThat(definition.getType()).isEqualTo("function");
        assertThat(definition.getFunction().getName()).isEqualTo("calculateHypotheticalReturn");
        assertThat(definition.getFunction().getDescription()).isNotBlank();
    }

    @Test
    void executeThrowsForNullArguments() {
        assertThatThrownBy(() -> tool.execute(null))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Arguments must not be null");
    }

    @Test
    void executeThrowsForMissingOpportunityCode() {
        assertThatThrownBy(() -> tool.execute(Map.of("units", 10)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Required argument 'opportunityCode' is missing");
    }

    @Test
    void executeThrowsForBlankOpportunityCode() {
        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "   ", "units", 10)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'opportunityCode' must not be blank");
    }

    @Test
    void executeThrowsForMissingUnits() {
        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-101")))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Required argument 'units' is missing");
    }

    @Test
    void executeThrowsForNonPositiveUnits() {
        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-101", "units", 0)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'units' must be a positive integer");
    }

    @Test
    void executeThrowsForNegativeUnits() {
        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-101", "units", -5)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'units' must be a positive integer");
    }

    @Test
    void executeThrowsForUnitsExceedingIntegerRange() {
        // TC15: 3,000,000,000 overflows intValue() to a negative value and
        // must be rejected as invalid, never wrapped into an amount.
        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-101", "units", 3_000_000_000L)))
            .isInstanceOfSatisfying(ToolExecutionException.class, ex -> {
                assertThat(ex.getCode()).isEqualTo("invalid_argument");
                assertThat(ex.getMessage()).isEqualTo("Argument 'units' must be a positive integer");
            });
        verifyNoInteractions(opportunityService, calculationService);
    }

    @Test
    void executeReturnsInvestmentAmount() {
        OpportunityResponse opportunity = new OpportunityResponse(
            1L, "OPP-101", "Test Fund", "Description",
            new BigDecimal("25000.00"), 40, "9-11", "Low", 24,
            "Exit conditions", "active",
            OffsetDateTime.parse("2026-01-01T00:00:00Z"),
            OffsetDateTime.parse("2026-01-01T00:00:00Z")
        );

        when(opportunityService.getOpportunityByCode("OPP-101")).thenReturn(opportunity);
        when(calculationService.calculateInvestmentAmount(new BigDecimal("25000.00"), 10))
            .thenReturn(new BigDecimal("250000.00"));

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101", "units", 10));

        assertThat(result.get("opportunityCode")).isEqualTo("OPP-101");
        assertThat(result.get("units")).isEqualTo(10);
        assertThat(result.get("unitsAvailable")).isEqualTo(40);
        assertThat(((BigDecimal) result.get("unitPrice"))).isEqualByComparingTo(new BigDecimal("25000.00"));
        assertThat(((BigDecimal) result.get("investmentAmount"))).isEqualByComparingTo(new BigDecimal("250000.00"));
        assertThat(result.get("expectedReturnPercent")).isEqualTo("9-11");
        assertThat(result).containsKey("expectedProfit");
        assertThat(result.get("expectedProfit")).isNull();
        assertThat((String) result.get("calculationLabel")).contains("Hypothetical");
        assertThat((String) result.get("note")).contains("return period is unspecified");
        assertThat((String) result.get("note"))
            .contains("Fees and taxes are not included and are not available in the data");
    }

    @Test
    void executeThrowsWhenUnitsExceedAvailableUnits() {
        when(opportunityService.getOpportunityByCode("OPP-101")).thenReturn(opportunity(40));

        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-101", "units", 41)))
            .isInstanceOfSatisfying(ToolExecutionException.class, ex -> {
                assertThat(ex.getCode()).isEqualTo("insufficient_units");
                assertThat(ex.getMessage())
                    .isEqualTo("Requested units (41) exceed available units (40) for opportunity OPP-101.");
            });
    }

    @Test
    void executeRejectsAnyPositiveUnitsWhenUnitsLeftIsZero() {
        when(opportunityService.getOpportunityByCode("OPP-101")).thenReturn(opportunity(0));

        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-101", "units", 1)))
            .isInstanceOfSatisfying(ToolExecutionException.class, ex -> {
                assertThat(ex.getCode()).isEqualTo("insufficient_units");
                assertThat(ex.getMessage())
                    .isEqualTo("Requested units (1) exceed available units (0) for opportunity OPP-101.");
            });
    }

    @Test
    void executeSucceedsWhenUnitsEqualAvailableUnits() {
        when(opportunityService.getOpportunityByCode("OPP-101")).thenReturn(opportunity(40));
        when(calculationService.calculateInvestmentAmount(new BigDecimal("25000.00"), 40))
            .thenReturn(new BigDecimal("1000000.00"));

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101", "units", 40));

        assertThat(result.get("unitsAvailable")).isEqualTo(40);
        assertThat(((BigDecimal) result.get("investmentAmount"))).isEqualByComparingTo(new BigDecimal("1000000.00"));
    }

    @Test
    void executeSucceedsWhenUnitsLeftIsNull() {
        when(opportunityService.getOpportunityByCode("OPP-101")).thenReturn(opportunity(null));
        when(calculationService.calculateInvestmentAmount(new BigDecimal("25000.00"), 10))
            .thenReturn(new BigDecimal("250000.00"));

        Map<String, Object> result = tool.execute(Map.of("opportunityCode", "OPP-101", "units", 10));

        assertThat(result).containsKey("unitsAvailable");
        assertThat(result.get("unitsAvailable")).isNull();
        assertThat(((BigDecimal) result.get("investmentAmount"))).isEqualByComparingTo(new BigDecimal("250000.00"));
    }

    private OpportunityResponse opportunity(Integer unitsLeft) {
        return new OpportunityResponse(
            1L, "OPP-101", "Test Fund", "Description",
            new BigDecimal("25000.00"), unitsLeft, "9-11", "Low", 24,
            "Exit conditions", "active",
            OffsetDateTime.parse("2026-01-01T00:00:00Z"),
            OffsetDateTime.parse("2026-01-01T00:00:00Z")
        );
    }

    @Test
    void executeThrowsForUnknownOpportunity() {
        when(opportunityService.getOpportunityByCode("OPP-999"))
            .thenThrow(new OpportunityNotFoundException("Opportunity not found with code: OPP-999"));

        assertThatThrownBy(() -> tool.execute(Map.of("opportunityCode", "OPP-999", "units", 10)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Opportunity not found with code: OPP-999");
    }
}
