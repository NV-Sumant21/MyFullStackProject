package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.service.OpportunityService;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class GetOpportunityByCodeTool implements ToolExecutor {

    private static final String TOOL_NAME = "getOpportunityByCode";
    private static final AiToolDefinition DEFINITION = buildDefinition();

    private final OpportunityService opportunityService;

    public GetOpportunityByCodeTool(OpportunityService opportunityService) {
        this.opportunityService = opportunityService;
    }

    private static AiToolDefinition buildDefinition() {
        AiToolDefinition definition = new AiToolDefinition();
        definition.setType("function");
        AiToolDefinition.Function function = new AiToolDefinition.Function();
        function.setName(TOOL_NAME);
        function.setDescription("Fetch a single investment opportunity by its code");
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        Map<String, Object> codeParam = new HashMap<>();
        codeParam.put("type", "string");
        codeParam.put("description", "The unique code of the opportunity");
        properties.put("code", codeParam);
        parameters.put("properties", properties);
        parameters.put("required", List.of("code"));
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

        Object codeObj = arguments.get("code");
        if (codeObj == null) {
            throw new ToolExecutionException("missing_argument", "Required argument 'code' is missing");
        }

        String code;
        try {
            code = codeObj.toString().trim();
        } catch (Exception e) {
            throw new ToolExecutionException("invalid_argument", "Argument 'code' must be a string");
        }

        if (code.isEmpty()) {
            throw new ToolExecutionException("invalid_argument", "Argument 'code' must not be blank");
        }

        try {
            com.smartinvest.dto.OpportunityResponse opportunity = opportunityService.getOpportunityByCode(code);
            Map<String, Object> result = new HashMap<>();
            result.put("id", opportunity.id());
            result.put("code", opportunity.code());
            result.put("name", opportunity.name());
            result.put("description", opportunity.description());
            result.put("unitPrice", opportunity.unitPrice());
            result.put("unitsLeft", opportunity.unitsLeft());
            result.put("expectedReturnPercent", opportunity.expectedReturnPercent());
            result.put("riskLevel", opportunity.riskLevel());
            result.put("lockInMonths", opportunity.lockInMonths());
            result.put("exitConditions", opportunity.exitConditions());
            result.put("status", opportunity.status());
            result.put("createdAt", opportunity.createdAt());
            result.put("updatedAt", opportunity.updatedAt());
            return result;
        } catch (com.smartinvest.exception.OpportunityNotFoundException e) {
            throw new ToolExecutionException("not_found", "Opportunity not found with code: " + code);
        } catch (Exception e) {
            throw new ToolExecutionException("execution_failed", "Failed to fetch opportunity");
        }
    }
}