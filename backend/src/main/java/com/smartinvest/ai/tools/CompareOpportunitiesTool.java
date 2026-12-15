package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import com.smartinvest.service.OpportunityService;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class CompareOpportunitiesTool implements ToolExecutor {

    private static final String TOOL_NAME = "compareOpportunities";
    private static final AiToolDefinition DEFINITION = buildDefinition();

    private final OpportunityService opportunityService;

    public CompareOpportunitiesTool(OpportunityService opportunityService) {
        this.opportunityService = opportunityService;
    }

    private static AiToolDefinition buildDefinition() {
        AiToolDefinition definition = new AiToolDefinition();
        definition.setType("function");
        AiToolDefinition.Function function = new AiToolDefinition.Function();
        function.setName(TOOL_NAME);
        function.setDescription("Compare 2-5 investment opportunities by their codes");
        
        Map<String, Object> parameters = new HashMap<>();
        parameters.put("type", "object");
        Map<String, Object> properties = new HashMap<>();
        Map<String, Object> codesParam = new HashMap<>();
        codesParam.put("type", "array");
        codesParam.put("description", "List of 2-5 opportunity codes to compare");
        Map<String, Object> items = new HashMap<>();
        items.put("type", "string");
        codesParam.put("items", items);
        codesParam.put("minItems", 2);
        codesParam.put("maxItems", 5);
        properties.put("codes", codesParam);
        parameters.put("properties", properties);
        parameters.put("required", List.of("codes"));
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

        Object codesObj = arguments.get("codes");
        if (codesObj == null) {
            throw new ToolExecutionException("missing_argument", "Required argument 'codes' is missing");
        }

        List<?> codesList;
        try {
            codesList = (List<?>) codesObj;
        } catch (ClassCastException e) {
            throw new ToolExecutionException("invalid_argument", "Argument 'codes' must be an array of strings");
        }

        if (codesList.size() < 2 || codesList.size() > 5) {
            throw new ToolExecutionException("invalid_argument", "Argument 'codes' must contain 2 to 5 items");
        }

        List<String> codes = codesList.stream()
                .map(obj -> {
                    if (obj == null) {
                        throw new ToolExecutionException("invalid_argument", "All codes must be non-null strings");
                    }
                    String s = obj.toString().trim();
                    if (s.isEmpty()) {
                        throw new ToolExecutionException("invalid_argument", "All codes must be non-blank strings");
                    }
                    return s;
                })
                .collect(Collectors.toList());

        // Check for duplicates
        if (codes.size() != new java.util.HashSet<>(codes).size()) {
            throw new ToolExecutionException("invalid_argument", "Duplicate opportunity codes are not allowed");
        }

        try {
            com.smartinvest.dto.CompareOpportunitiesRequest request = 
                new com.smartinvest.dto.CompareOpportunitiesRequest(codes);
            com.smartinvest.dto.CompareOpportunitiesResponse response = opportunityService.compareOpportunities(request);
            
            Map<String, Object> result = new HashMap<>();
            result.put("opportunities", response.opportunities().stream()
                .map(opp -> {
                    Map<String, Object> map = new HashMap<>();
                    map.put("id", opp.id());
                    map.put("code", opp.code());
                    map.put("name", opp.name());
                    map.put("description", opp.description());
                    map.put("unitPrice", opp.unitPrice());
                    map.put("unitsLeft", opp.unitsLeft());
                    map.put("expectedReturnPercent", opp.expectedReturnPercent());
                    map.put("riskLevel", opp.riskLevel());
                    map.put("lockInMonths", opp.lockInMonths());
                    map.put("exitConditions", opp.exitConditions());
                    map.put("status", opp.status());
                    map.put("createdAt", opp.createdAt());
                    map.put("updatedAt", opp.updatedAt());
                    return map;
                })
                .collect(java.util.stream.Collectors.toList()));
            return result;
        } catch (com.smartinvest.exception.OpportunityNotFoundException e) {
            throw new ToolExecutionException("not_found", e.getMessage());
        } catch (IllegalArgumentException e) {
            throw new ToolExecutionException("invalid_argument", e.getMessage());
        } catch (Exception e) {
            throw new ToolExecutionException("execution_failed", "Failed to compare opportunities");
        }
    }
}