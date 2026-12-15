package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.dto.InvestorProfileSummary;
import com.smartinvest.exception.InvestorProfileNotFoundException;
import com.smartinvest.service.InvestorProfileService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetInvestorProfileToolTest {

    @Mock
    private InvestorProfileService investorProfileService;

    @InjectMocks
    private GetInvestorProfileTool tool;

    @Test
    void getNameReturnsCorrectName() {
        assertThat(tool.getName()).isEqualTo("getInvestorProfile");
    }

    @Test
    void getDefinitionReturnsFunctionType() {
        AiToolDefinition definition = tool.getDefinition();

        assertThat(definition.getType()).isEqualTo("function");
        assertThat(definition.getFunction().getName()).isEqualTo("getInvestorProfile");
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
    void executeReturnsProfileWithoutEmail() {
        InvestorProfileSummary profile = new InvestorProfileSummary(1L, "Test Investor", "Medium", "Long-term");

        when(investorProfileService.getInvestorProfileById(1L)).thenReturn(profile);

        Map<String, Object> result = tool.execute(Map.of("profileId", 1L));

        assertThat(result.get("id")).isEqualTo(1L);
        assertThat(result.get("name")).isEqualTo("Test Investor");
        assertThat(result.get("riskTolerance")).isEqualTo("Medium");
        assertThat(result.get("investmentHorizon")).isEqualTo("Long-term");
        assertThat(result).doesNotContainKey("email");
    }

    @Test
    void executeThrowsForUnknownProfile() {
        when(investorProfileService.getInvestorProfileById(999L))
            .thenThrow(new InvestorProfileNotFoundException("Investor profile not found with id: 999"));

        assertThatThrownBy(() -> tool.execute(Map.of("profileId", 999L)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Investor profile not found with id: 999");
    }
}
