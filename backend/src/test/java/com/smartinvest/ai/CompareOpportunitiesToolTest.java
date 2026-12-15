package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.dto.CompareOpportunitiesResponse;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CompareOpportunitiesToolTest {

    @Mock
    private OpportunityService opportunityService;

    @InjectMocks
    private CompareOpportunitiesTool tool;

    @Test
    void getNameReturnsCorrectName() {
        assertThat(tool.getName()).isEqualTo("compareOpportunities");
    }

    @Test
    void getDefinitionReturnsFunctionType() {
        AiToolDefinition definition = tool.getDefinition();

        assertThat(definition.getType()).isEqualTo("function");
        assertThat(definition.getFunction().getName()).isEqualTo("compareOpportunities");
    }

    @Test
    void executeThrowsForNullArguments() {
        assertThatThrownBy(() -> tool.execute(null))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Arguments must not be null");
    }

    @Test
    void executeThrowsForMissingCodes() {
        assertThatThrownBy(() -> tool.execute(Map.of()))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Required argument 'codes' is missing");
    }

    @Test
    void executeThrowsForLessThanTwoCodes() {
        assertThatThrownBy(() -> tool.execute(Map.of("codes", List.of("OPP-101"))))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'codes' must contain 2 to 5 items");
    }

    @Test
    void executeThrowsForMoreThanFiveCodes() {
        assertThatThrownBy(() -> tool.execute(Map.of("codes", List.of("OPP-101", "OPP-102", "OPP-103", "OPP-104", "OPP-105", "OPP-106"))))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Argument 'codes' must contain 2 to 5 items");
    }

    @Test
    void executeThrowsForDuplicateCodes() {
        assertThatThrownBy(() -> tool.execute(Map.of("codes", List.of("OPP-101", "OPP-101"))))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Duplicate opportunity codes are not allowed");
    }

    @Test
    void executeReturnsComparedOpportunities() {
        OpportunityResponse opp1 = new OpportunityResponse(
            1L, "OPP-101", "Fund A", "Desc A", new BigDecimal("10000.00"), 10,
            "9-11", "Low", 24, "Exit A", "active",
            OffsetDateTime.parse("2026-01-01T00:00:00Z"), OffsetDateTime.parse("2026-01-01T00:00:00Z")
        );
        OpportunityResponse opp2 = new OpportunityResponse(
            2L, "OPP-102", "Fund B", "Desc B", new BigDecimal("20000.00"), 20,
            "10-15", "Medium", 36, "Exit B", "active",
            OffsetDateTime.parse("2026-01-01T00:00:00Z"), OffsetDateTime.parse("2026-01-01T00:00:00Z")
        );

        CompareOpportunitiesResponse response = new CompareOpportunitiesResponse(List.of(opp1, opp2));
        when(opportunityService.compareOpportunities(new com.smartinvest.dto.CompareOpportunitiesRequest(List.of("OPP-101", "OPP-102"))))
            .thenReturn(response);

        Map<String, Object> result = tool.execute(Map.of("codes", List.of("OPP-101", "OPP-102")));

        assertThat(result.get("opportunities")).isEqualTo(List.of(
            opportunityMap(
                1L, "OPP-101", "Fund A", "Desc A",
                new BigDecimal("10000.00"), 10,
                "9-11", "Low", 24, "Exit A", "active"
            ),
            opportunityMap(
                2L, "OPP-102", "Fund B", "Desc B",
                new BigDecimal("20000.00"), 20,
                "10-15", "Medium", 36, "Exit B", "active"
            )
        ));
    }

    private static Map<String, Object> opportunityMap(
            Long id, String code, String name, String description,
            BigDecimal unitPrice, Integer unitsLeft,
            String expectedReturnPercent, String riskLevel, Integer lockInMonths,
            String exitConditions, String status) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", id);
        map.put("code", code);
        map.put("name", name);
        map.put("description", description);
        map.put("unitPrice", unitPrice);
        map.put("unitsLeft", unitsLeft);
        map.put("expectedReturnPercent", expectedReturnPercent);
        map.put("riskLevel", riskLevel);
        map.put("lockInMonths", lockInMonths);
        map.put("exitConditions", exitConditions);
        map.put("status", status);
        map.put("createdAt", OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        map.put("updatedAt", OffsetDateTime.parse("2026-01-01T00:00:00Z"));
        return map;
    }

    @Test
    void executeThrowsForUnknownOpportunity() {
        when(opportunityService.compareOpportunities(new com.smartinvest.dto.CompareOpportunitiesRequest(List.of("OPP-101", "OPP-999"))))
            .thenThrow(new OpportunityNotFoundException("Opportunities not found with codes: OPP-999"));

        assertThatThrownBy(() -> tool.execute(Map.of("codes", List.of("OPP-101", "OPP-999"))))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Opportunities not found with codes: OPP-999");
    }
}
