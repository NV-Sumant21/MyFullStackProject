package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Component
public class ToolRegistry {

    private final Map<String, ToolExecutor> executors;
    private final Map<String, AiToolDefinition> definitions;

    public ToolRegistry(List<ToolExecutor> toolExecutors) {
        if (toolExecutors == null || toolExecutors.isEmpty()) {
            throw new ToolExecutionException("startup_validation", "No tool executors provided");
        }

        this.executors = new HashMap<>();
        this.definitions = new HashMap<>();

        for (ToolExecutor executor : toolExecutors) {
            String name = executor.getName();
            if (name == null || name.isBlank()) {
                throw new ToolExecutionException("startup_validation", "Tool executor has blank name");
            }
            if (executors.containsKey(name)) {
                throw new ToolExecutionException("startup_validation", "Duplicate tool name: " + name);
            }
            if (executor.getDefinition() == null) {
                throw new ToolExecutionException("startup_validation", "Tool '" + name + "' has null definition");
            }
            if (!name.equals(executor.getDefinition().getFunction().getName())) {
                throw new ToolExecutionException("startup_validation", 
                    "Tool executor name '" + name + "' does not match definition name '" + executor.getDefinition().getFunction().getName() + "'");
            }
            if (!"function".equals(executor.getDefinition().getType())) {
                throw new ToolExecutionException("startup_validation", 
                    "Tool '" + name + "' definition type must be 'function'");
            }

            executors.put(name, executor);
            definitions.put(name, executor.getDefinition());
        }

        Set<String> expectedTools = Set.of(
            "getOpportunityByCode",
            "listOpportunities",
            "compareOpportunities",
            "getInvestorProfile",
            "calculateHypotheticalReturn",
            "checkSuitability",
            "getExitConditions"
        );

        if (executors.size() != expectedTools.size()) {
            throw new ToolExecutionException("startup_validation", 
                "Expected exactly " + expectedTools.size() + " tools, found " + executors.size());
        }

        for (String expected : expectedTools) {
            if (!executors.containsKey(expected)) {
                throw new ToolExecutionException("startup_validation", "Missing required tool: " + expected);
            }
        }
    }

    public AiToolDefinition getDefinition(String name) {
        if (name == null || name.isBlank()) {
            throw new ToolExecutionException("unknown_tool", "Tool name must not be blank");
        }
        AiToolDefinition definition = definitions.get(name);
        if (definition == null) {
            throw new ToolExecutionException("unknown_tool", "Tool not found: " + name);
        }
        return definition;
    }

    public ToolExecutor getExecutor(String name) {
        if (name == null || name.isBlank()) {
            throw new ToolExecutionException("unknown_tool", "Tool name must not be blank");
        }
        ToolExecutor executor = executors.get(name);
        if (executor == null) {
            throw new ToolExecutionException("unknown_tool", "Tool not found: " + name);
        }
        return executor;
    }

    public List<AiToolDefinition> getAllDefinitions() {
        return List.copyOf(definitions.values());
    }
}