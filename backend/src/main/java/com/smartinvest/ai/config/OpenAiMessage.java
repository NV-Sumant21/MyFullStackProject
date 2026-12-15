package com.smartinvest.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.smartinvest.ai.dto.AiMessage;

@JsonInclude(JsonInclude.Include.NON_NULL)
public class OpenAiMessage {

    private String role;
    private String content;
    @JsonProperty("tool_calls")
    private List<OpenAiToolCall> toolCalls;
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

    public List<OpenAiToolCall> getToolCalls() {
        return toolCalls;
    }

    public void setToolCalls(List<OpenAiToolCall> toolCalls) {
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

    public static OpenAiMessage fromDto(AiMessage dto, ObjectMapper mapper) {
        OpenAiMessage message = new OpenAiMessage();
        message.setRole(dto.getRole());
        message.setContent(dto.getContent());
        message.setToolCallId(dto.getToolCallId());
        message.setName(dto.getName());
        if (dto.getToolCalls() != null) {
            message.setToolCalls(dto.getToolCalls().stream()
                .map(tc -> OpenAiToolCall.fromDto(tc, mapper))
                .toList());
        }
        return message;
    }

    public AiMessage toDto(ObjectMapper mapper) {
        AiMessage dto = new AiMessage();
        dto.setRole(this.role);
        dto.setContent(this.content);
        dto.setToolCallId(this.toolCallId);
        dto.setName(this.name);
        if (this.toolCalls != null) {
            dto.setToolCalls(this.toolCalls.stream()
                .map(tc -> tc.toDto(mapper))
                .toList());
        }
        return dto;
    }
}
