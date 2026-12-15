package com.smartinvest.ai.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

public class AiChatRequest {

    private String model;
    private List<AiMessage> messages;
    private List<AiToolDefinition> tools;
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

    public List<AiMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<AiMessage> messages) {
        this.messages = messages;
    }

    public List<AiToolDefinition> getTools() {
        return tools;
    }

    public void setTools(List<AiToolDefinition> tools) {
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
}
