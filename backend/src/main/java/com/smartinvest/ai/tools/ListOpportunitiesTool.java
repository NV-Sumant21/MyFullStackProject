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
public class ListOpportunitiesTool implements ToolExecutor {

    private static final String TOOL_NAME = "listOpportunities";
    private static final AiToolDefinition DEFINITION = buildDefinition();

    private final OpportunityService opportunityService;

    public ListOpportunitiesTool(OpportunityService opportunityService) {
        this.opportunityService = opportunityService;
    }

    private static AiToolDefinition buildDefinition() {
        AiToolDefinition definition = new AiToolDefinition();
        definition.setType("function");
        AiToolDefinition.Function function = new AiToolDefinition.Function();
        function.setName(TOOL_NAME);
        function.setDescription("List all active investment opportunities");
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        parameters.put("properties", new HashMap<>());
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
        if (arguments != null && !arguments.isEmpty()) {
            throw new ToolExecutionException("invalid_arguments", "This tool accepts no arguments");
        }

        try {
            List<com.smartinvest.dto.OpportunityResponse> opportunities = opportunityService.listActiveOpportunities();
            Map<String, Object> result = new HashMap<>();
            result.put("opportunities", opportunities);
            return result;
        } catch (Exception e) {
            throw new ToolExecutionException("execution_failed", "Failed to list opportunities");
        }
    }
}