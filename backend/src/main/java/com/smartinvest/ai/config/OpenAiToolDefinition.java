package com.smartinvest.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.smartinvest.ai.dto.AiToolDefinition;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpenAiToolDefinition {

    private String type;
    private Function function;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public Function getFunction() {
        return function;
    }

    public void setFunction(Function function) {
        this.function = function;
    }

    public static OpenAiToolDefinition fromDto(AiToolDefinition dto, ObjectMapper mapper) {
        OpenAiToolDefinition def = new OpenAiToolDefinition();
        def.setType(dto.getType());
        if (dto.getFunction() != null) {
            def.setFunction(Function.fromDto(dto.getFunction(), mapper));
        }
        return def;
    }

    public AiToolDefinition toDto(ObjectMapper mapper) {
        AiToolDefinition dto = new AiToolDefinition();
        dto.setType(this.type);
        if (this.function != null) {
            dto.setFunction(this.function.toDto(mapper));
        }
        return dto;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Function {

        private String name;
        private String description;
        private Map<String, Object> parameters;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getDescription() {
            return description;
        }

        public void setDescription(String description) {
            this.description = description;
        }

        public Map<String, Object> getParameters() {
            return parameters;
        }

        public void setParameters(Map<String, Object> parameters) {
            this.parameters = parameters;
        }

        public static Function fromDto(AiToolDefinition.Function dto, ObjectMapper mapper) {
            Function function = new Function();
            function.setName(dto.getName());
            function.setDescription(dto.getDescription());
            function.setParameters(dto.getParameters());
            return function;
        }

        public AiToolDefinition.Function toDto(ObjectMapper mapper) {
            AiToolDefinition.Function dto = new AiToolDefinition.Function();
            dto.setName(this.name);
            dto.setDescription(this.description);
            dto.setParameters(this.parameters);
            return dto;
        }
    }
}
