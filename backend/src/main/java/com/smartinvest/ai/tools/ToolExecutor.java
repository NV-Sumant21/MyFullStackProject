package com.smartinvest.ai.tools;

import com.smartinvest.ai.dto.AiToolDefinition;

import java.util.Map;

public interface ToolExecutor {

    String getName();

    AiToolDefinition getDefinition();

    Map<String, Object> execute(Map<String, Object> arguments);
}