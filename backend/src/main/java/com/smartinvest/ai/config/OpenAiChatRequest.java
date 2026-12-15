package com.smartinvest.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.smartinvest.ai.dto.AiChatRequest;
import com.smartinvest.ai.dto.AiMessage;
import com.smartinvest.ai.dto.AiToolDefinition;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpenAiChatRequest {

    private String model;
    private List<OpenAiMessage> messages;
    private List<OpenAiToolDefinition> tools;
    @JsonProperty("tool_choice")
    private String toolChoice;
    private Double temperature;
    @JsonProperty("max_tokens")
    private Integer maxTokens;

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<OpenAiMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<OpenAiMessage> messages) {
        this.messages = messages;
    }

    public List<OpenAiToolDefinition> getTools() {
        return tools;
    }

    public void setTools(List<OpenAiToolDefinition> tools) {
        this.tools = tools;
    }

    public String getToolChoice() {
        return toolChoice;
    }

    public void setToolChoice(String toolChoice) {
        this.toolChoice = toolChoice;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    public static OpenAiChatRequest fromDto(AiChatRequest dto, ObjectMapper mapper) {
        OpenAiChatRequest request = new OpenAiChatRequest();
        request.setModel(dto.getModel());
        request.setToolChoice(dto.getToolChoice());
        request.setTemperature(dto.getTemperature());
        request.setMaxTokens(dto.getMaxTokens());
        if (dto.getMessages() != null) {
            request.setMessages(dto.getMessages().stream()
                .map(m -> OpenAiMessage.fromDto(m, mapper))
                .toList());
        }
        if (dto.getTools() != null) {
            request.setTools(dto.getTools().stream()
                .map(t -> OpenAiToolDefinition.fromDto(t, mapper))
                .toList());
        }
        return request;
    }
}
