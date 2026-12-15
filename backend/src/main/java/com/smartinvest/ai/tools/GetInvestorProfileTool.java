package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.dto.InvestorProfileSummary;
import com.smartinvest.service.InvestorProfileService;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class GetInvestorProfileTool implements ToolExecutor {

    private static final String TOOL_NAME = "getInvestorProfile";
    private static final AiToolDefinition DEFINITION = buildDefinition();

    private final InvestorProfileService investorProfileService;

    public GetInvestorProfileTool(InvestorProfileService investorProfileService) {
        this.investorProfileService = investorProfileService;
    }

    private static AiToolDefinition buildDefinition() {
        AiToolDefinition definition = new AiToolDefinition();
        definition.setType("function");
        AiToolDefinition.Function function = new AiToolDefinition.Function();
        function.setName(TOOL_NAME);
        function.setDescription("Fetch an investor profile by ID. Returns only id, name, riskTolerance, and investmentHorizon (email is excluded for privacy).");
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        Map<String, Object> profileIdParam = new HashMap<>();
        profileIdParam.put("type", "integer");
        profileIdParam.put("description", "The unique ID of the investor profile");
        properties.put("profileId", profileIdParam);
        parameters.put("properties", properties);
        parameters.put("required", List.of("profileId"));
        function.setParameters(parameters);
        definition.setFunction(function);
        return definition;
    }

    @Override
    public String getName() {
        return TOOL_NAME;
    }

    @Override
    public AiToolDefinition getDefinition() {
        return DEFINITION;
    }

    @Override
    public Map<String, Object> execute(Map<String, Object> arguments) {
        if (arguments == null) {
            throw new ToolExecutionException("invalid_arguments", "Arguments must not be null");
        }

        Object profileIdObj = arguments.get("profileId");
        if (profileIdObj == null) {
            throw new ToolExecutionException("missing_argument", "Required argument 'profileId' is missing");
        }

        Long profileId;
        try {
            if (profileIdObj instanceof Number) {
                profileId = ((Number) profileIdObj).longValue();
            } else {
                profileId = Long.parseLong(profileIdObj.toString());
            }
        } catch (NumberFormatException e) {
            throw new ToolExecutionException("invalid_argument", "Argument 'profileId' must be a valid integer");
        }

        if (profileId <= 0) {
            throw new ToolExecutionException("invalid_argument", "Argument 'profileId' must be a positive integer");
        }

        try {
            InvestorProfileSummary profile = investorProfileService.getInvestorProfileById(profileId);
            
            Map<String, Object> result = new HashMap<>();
            result.put("id", profile.id());
            result.put("name", profile.name());
            result.put("riskTolerance", profile.riskTolerance());
            result.put("investmentHorizon", profile.investmentHorizon());
            return result;
        } catch (com.smartinvest.exception.InvestorProfileNotFoundException e) {
            throw new ToolExecutionException("not_found", "Investor profile not found with id: " + profileId);
        } catch (Exception e) {
            throw new ToolExecutionException("execution_failed", "Failed to fetch investor profile");
        }
    }
}