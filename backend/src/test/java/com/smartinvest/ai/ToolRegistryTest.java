package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;
import com.smartinvest.ai.tools.exception.ToolExecutionException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ToolRegistryTest {

    private static final String TOOL_NAME = "testTool";

    private ToolExecutor createExecutor(String name) {
        return new ToolExecutor() {
            @Override
            public String getName() {
                return name;
            }

            @Override
            public AiToolDefinition getDefinition() {
                AiToolDefinition definition = new AiToolDefinition();
                definition.setType("function");
                AiToolDefinition.Function function = new AiToolDefinition.Function();
                function.setName(name);
                definition.setFunction(function);
                return definition;
            }

            @Override
            public Map<String, Object> execute(Map<String, Object> arguments) {
                return new HashMap<>();
            }
        };
    }

    @Test
    void registryAcceptsSevenValidTools() {
        ToolExecutor e1 = createExecutor("getOpportunityByCode");
        ToolExecutor e2 = createExecutor("listOpportunities");
        ToolExecutor e3 = createExecutor("compareOpportunities");
        ToolExecutor e4 = createExecutor("getInvestorProfile");
        ToolExecutor e5 = createExecutor("calculateHypotheticalReturn");
        ToolExecutor e6 = createExecutor("checkSuitability");
        ToolExecutor e7 = createExecutor("getExitConditions");

        ToolRegistry registry = new ToolRegistry(List.of(e1, e2, e3, e4, e5, e6, e7));

        assertThat(registry.getAllDefinitions()).hasSize(7);
    }

    @Test
    void registryThrowsForNullToolExecutors() {
        assertThatThrownBy(() -> new ToolRegistry(null))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("No tool executors provided");
    }

    @Test
    void registryThrowsForEmptyToolExecutors() {
        assertThatThrownBy(() -> new ToolRegistry(List.of()))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("No tool executors provided");
    }

    @Test
    void registryThrowsForBlankToolName() {
        ToolExecutor executor = createExecutor("   ");

        assertThatThrownBy(() -> new ToolRegistry(List.of(executor)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Tool executor has blank name");
    }

    @Test
    void registryThrowsForDuplicateToolName() {
        ToolExecutor e1 = createExecutor("duplicateTool");
        ToolExecutor e2 = createExecutor("duplicateTool");

        assertThatThrownBy(() -> new ToolRegistry(List.of(e1, e2)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Duplicate tool name: duplicateTool");
    }

    @Test
    void registryThrowsForNullDefinition() {
        ToolExecutor executor = new ToolExecutor() {
            @Override
            public String getName() {
                return "nullDefTool";
            }

            @Override
            public AiToolDefinition getDefinition() {
                return null;
            }

            @Override
            public Map<String, Object> execute(Map<String, Object> arguments) {
                return new HashMap<>();
            }
        };

        assertThatThrownBy(() -> new ToolRegistry(List.of(executor)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Tool 'nullDefTool' has null definition");
    }

    @Test
    void registryThrowsWhenExecutorNameDoesNotMatchDefinitionName() {
        ToolExecutor executor = new ToolExecutor() {
            @Override
            public String getName() {
                return "executorName";
            }

            @Override
            public AiToolDefinition getDefinition() {
                AiToolDefinition definition = new AiToolDefinition();
                definition.setType("function");
                AiToolDefinition.Function function = new AiToolDefinition.Function();
                function.setName("definitionName");
                definition.setFunction(function);
                return definition;
            }

            @Override
            public Map<String, Object> execute(Map<String, Object> arguments) {
                return new HashMap<>();
            }
        };

        assertThatThrownBy(() -> new ToolRegistry(List.of(executor)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessageContaining("does not match definition name");
    }

    @Test
    void registryThrowsWhenDefinitionTypeIsNotFunction() {
        ToolExecutor executor = new ToolExecutor() {
            @Override
            public String getName() {
                return "wrongTypeTool";
            }

            @Override
            public AiToolDefinition getDefinition() {
                AiToolDefinition definition = new AiToolDefinition();
                definition.setType("not-function");
                AiToolDefinition.Function function = new AiToolDefinition.Function();
                function.setName("wrongTypeTool");
                definition.setFunction(function);
                return definition;
            }

            @Override
            public Map<String, Object> execute(Map<String, Object> arguments) {
                return new HashMap<>();
            }
        };

        assertThatThrownBy(() -> new ToolRegistry(List.of(executor)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Tool 'wrongTypeTool' definition type must be 'function'");
    }

    @Test
    void registryThrowsForWrongNumberOfTools() {
        ToolExecutor e1 = createExecutor("tool1");
        ToolExecutor e2 = createExecutor("tool2");

        assertThatThrownBy(() -> new ToolRegistry(List.of(e1, e2)))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Expected exactly 7 tools, found 2");
    }

    private List<ToolExecutor> createAllSevenTools() {
        return List.of(
            createExecutor("getOpportunityByCode"),
            createExecutor("listOpportunities"),
            createExecutor("compareOpportunities"),
            createExecutor("getInvestorProfile"),
            createExecutor("calculateHypotheticalReturn"),
            createExecutor("checkSuitability"),
            createExecutor("getExitConditions")
        );
    }

    @Test
    void getDefinitionReturnsDefinitionForValidTool() {
        ToolRegistry registry = new ToolRegistry(createAllSevenTools());

        AiToolDefinition definition = registry.getDefinition("getOpportunityByCode");

        assertThat(definition).isNotNull();
        assertThat(definition.getFunction().getName()).isEqualTo("getOpportunityByCode");
    }

    @Test
    void getDefinitionThrowsForBlankName() {
        ToolRegistry registry = new ToolRegistry(createAllSevenTools());

        assertThatThrownBy(() -> registry.getDefinition("   "))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Tool name must not be blank");
    }

    @Test
    void getDefinitionThrowsForUnknownTool() {
        ToolRegistry registry = new ToolRegistry(createAllSevenTools());

        assertThatThrownBy(() -> registry.getDefinition("unknownTool"))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Tool not found: unknownTool");
    }

    @Test
    void getExecutorReturnsExecutorForValidTool() {
        ToolExecutor executor = createExecutor("getOpportunityByCode");
        List<ToolExecutor> allTools = new ArrayList<>(createAllSevenTools());
        allTools.set(0, executor);
        ToolRegistry registry = new ToolRegistry(allTools);

        ToolExecutor result = registry.getExecutor("getOpportunityByCode");

        assertThat(result).isSameAs(executor);
    }

    @Test
    void getExecutorThrowsForBlankName() {
        ToolRegistry registry = new ToolRegistry(createAllSevenTools());

        assertThatThrownBy(() -> registry.getExecutor("   "))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Tool name must not be blank");
    }

    @Test
    void getExecutorThrowsForUnknownTool() {
        ToolRegistry registry = new ToolRegistry(createAllSevenTools());

        assertThatThrownBy(() -> registry.getExecutor("unknownTool"))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Tool not found: unknownTool");
    }

    @Test
    void getAllDefinitionsReturnsCopiedList() {
        ToolRegistry registry = new ToolRegistry(createAllSevenTools());

        List<AiToolDefinition> definitions = registry.getAllDefinitions();

        assertThat(definitions).hasSize(7);
        assertThat(definitions)
            .extracting(d -> d.getFunction().getName())
            .contains("getOpportunityByCode", "listOpportunities", "compareOpportunities",
                "getInvestorProfile", "calculateHypotheticalReturn", "checkSuitability", "getExitConditions");
    }

    @Test
    void registryThrowsForMissingRequiredTool() {
        List<ToolExecutor> sixTools = new ArrayList<>(createAllSevenTools());
        sixTools.removeIf(e -> e.getName().equals("getExitConditions"));
        sixTools.add(createExecutor("extraTool"));

        assertThatThrownBy(() -> new ToolRegistry(sixTools))
            .isInstanceOf(ToolExecutionException.class)
            .hasMessage("Missing required tool: getExitConditions");
    }
}
