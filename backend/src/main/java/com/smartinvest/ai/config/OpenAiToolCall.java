package com.smartinvest.ai.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartinvest.ai.dto.AiToolCall;
import com.smartinvest.exception.AiProviderException;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpenAiToolCall {

    private String id;
    private String type;
    private Function function;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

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

    public static OpenAiToolCall fromDto(AiToolCall dto, ObjectMapper mapper) {
        OpenAiToolCall call = new OpenAiToolCall();
        call.setId(dto.getId());
        call.setType(dto.getType());
        if (dto.getFunction() != null) {
            call.setFunction(Function.fromDto(dto.getFunction(), mapper));
        }
        return call;
    }

    public AiToolCall toDto(ObjectMapper mapper) {
        AiToolCall dto = new AiToolCall();
        dto.setId(this.id);
        dto.setType(this.type);
        if (this.function != null) {
            dto.setFunction(this.function.toDto(mapper));
        }
        return dto;
    }

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public static class Function {

        private String name;
        private String arguments;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public String getArguments() {
            return arguments == null || arguments.isBlank() ? "{}" : arguments;
        }

        public void setArguments(String arguments) {
            this.arguments = arguments;
        }

        public static Function fromDto(AiToolCall.Function dto, ObjectMapper mapper) {
            Function function = new Function();
            function.setName(dto.getName());
            if (dto.getArguments() != null && !dto.getArguments().isEmpty()) {
                try {
                    function.setArguments(mapper.writeValueAsString(dto.getArguments()));
                } catch (JsonProcessingException e) {
                    throw new AiProviderException("serialization_error", "Failed to serialize tool call arguments", e);
                }
            } else {
                function.setArguments("{}");
            }
            return function;
        }

        public AiToolCall.Function toDto(ObjectMapper mapper) {
            AiToolCall.Function dto = new AiToolCall.Function();
            dto.setName(this.name);
            if (this.arguments != null && !this.arguments.trim().isEmpty()) {
                try {
                    @SuppressWarnings("unchecked")
                    java.util.Map<String, Object> parsed = mapper.readValue(this.arguments, java.util.Map.class);
                    dto.setArguments(parsed);
                } catch (JsonProcessingException e) {
                    throw new AiProviderException("malformed_arguments", "Failed to parse tool call arguments", e);
                }
            } else {
                dto.setArguments(java.util.Collections.emptyMap());
            }
            return dto;
        }
    }
}
