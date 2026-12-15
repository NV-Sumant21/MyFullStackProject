package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.dto.OpportunityResponse;
import com.smartinvest.service.OpportunityService;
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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ListOpportunitiesToolTest {

    @Mock
    private OpportunityService opportunityService;

    @InjectMocks
    private ListOpportunitiesTool tool;

    @Test
    void getNameReturnsCorrectName() {
        assertThat(tool.getName()).isEqualTo("listOpportunities");
    }

    @Test
    void getDefinitionReturnsFunctionType() {
        AiToolDefinition definition = tool.getDefinition();

        assertThat(definition.getType()).isEqualTo("function");
        assertThat(definition.getFunction().getName()).isEqualTo("listOpportunities");
        assertThat(definition.getFunction().getDescription()).isNotBlank();
    }

    @Test
    void executeThrowsForNonEmptyArguments() {
        assertThatThrownBy(() -> tool.execute(Map.of("foo", "bar")))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("This tool accepts no arguments");
    }

    @Test
    void executeReturnsActiveOpportunities() {
        OpportunityResponse opp = new OpportunityResponse(
            1L, "OPP-101", "Test Fund", "Description",
            new BigDecimal("25000.00"), 40, "9-11", "Low", 24,
            "Exit conditions", "active",
            OffsetDateTime.parse("2026-01-01T00:00:00Z"),
            OffsetDateTime.parse("2026-01-01T00:00:00Z")
        );

        when(opportunityService.listActiveOpportunities()).thenReturn(List.of(opp));

        Map<String, Object> result = tool.execute(Map.of());

        assertThat(result.get("opportunities")).isEqualTo(List.of(opp));
    }
}
