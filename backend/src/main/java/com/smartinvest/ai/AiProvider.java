package com.smartinvest.ai;

import com.smartinvest.ai.dto.AiChatRequest;
import com.smartinvest.ai.dto.AiChatResponse;

public interface AiProvider {

    AiChatResponse chat(AiChatRequest request);
}
