package com.smartinvest.ai.dto;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;

public class AiMessage {

    private String role;
    private String content;
    @JsonProperty("tool_calls")
    private List<AiToolCall> toolCalls;
    @JsonProperty("tool_call_id")
    private String toolCallId;
    private String name;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public List<AiToolCall> getToolCalls() {
        return toolCalls;
    }

    public void setToolCalls(List<AiToolCall> toolCalls) {
        this.toolCalls = toolCalls;
    }

    public String getToolCallId() {
        return toolCallId;
    }

    public void setToolCallId(String toolCallId) {
        this.toolCallId = toolCallId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
