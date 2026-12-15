package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.service.OpportunityService;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class GetExitConditionsTool implements ToolExecutor {

    private static final String TOOL_NAME = "getExitConditions";
    private static final AiToolDefinition DEFINITION = buildDefinition();

    private final OpportunityService opportunityService;

    public GetExitConditionsTool(OpportunityService opportunityService) {
        this.opportunityService = opportunityService;
    }

    private static AiToolDefinition buildDefinition() {
        AiToolDefinition definition = new AiToolDefinition();
        definition.setType("function");
        AiToolDefinition.Function function = new AiToolDefinition.Function();
        function.setName(TOOL_NAME);
        function.setDescription("Fetch the exit conditions for an opportunity by its code");
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        Map<String, Object> codeParam = new HashMap<>();
        codeParam.put("type", "string");
        codeParam.put("description", "The unique code of the opportunity");
        properties.put("opportunityCode", codeParam);
        parameters.put("properties", properties);
        parameters.put("required", List.of("opportunityCode"));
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

        Object codeObj = arguments.get("opportunityCode");
        if (codeObj == null) {
            throw new ToolExecutionException("missing_argument", "Required argument 'opportunityCode' is missing");
        }

        String opportunityCode;
        try {
            opportunityCode = codeObj.toString().trim();
        } catch (Exception e) {
            throw new ToolExecutionException("invalid_argument", "Argument 'opportunityCode' must be a string");
        }

        if (opportunityCode.isEmpty()) {
            throw new ToolExecutionException("invalid_argument", "Argument 'opportunityCode' must not be blank");
        }

        try {
            com.smartinvest.entity.Opportunity opportunity = opportunityService.getOpportunityEntityByCode(opportunityCode);
            
            Map<String, Object> result = new HashMap<>();
            result.put("opportunityCode", opportunityCode);
            result.put("exitConditions", opportunity.getExitConditions());
            result.put("lockInMonths", opportunity.getLockInMonths());

            List<String> unavailableFields = new ArrayList<>();
            if (opportunity.getExitConditions() == null || opportunity.getExitConditions().isBlank()) {
                unavailableFields.add("exitConditions");
            }
            if (opportunity.getLockInMonths() == null) {
                unavailableFields.add("lockInMonths");
            }
            if (!unavailableFields.isEmpty()) {
                result.put("unavailableFields", unavailableFields);
            }
            return result;
        } catch (com.smartinvest.exception.OpportunityNotFoundException e) {
            throw new ToolExecutionException("not_found", "Opportunity not found with code: " + opportunityCode);
        } catch (Exception e) {
            throw new ToolExecutionException("execution_failed", "Failed to fetch exit conditions");
        }
    }
}