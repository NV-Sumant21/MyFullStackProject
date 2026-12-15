package com.smartinvest.ai.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.smartinvest.ai.dto.AiChatResponse;

public class OpenAiChatResponse {

    private String id;
    private String object;
    private Long created;
    private String model;
    private List<OpenAiChoice> choices;
    private OpenAiUsage usage;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getObject() {
        return object;
    }

    public void setObject(String object) {
        this.object = object;
    }

    public Long getCreated() {
        return created;
    }

    public void setCreated(Long created) {
        this.created = created;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<OpenAiChoice> getChoices() {
        return choices;
    }

    public void setChoices(List<OpenAiChoice> choices) {
        this.choices = choices;
    }

    public OpenAiUsage getUsage() {
        return usage;
    }

    public void setUsage(OpenAiUsage usage) {
        this.usage = usage;
    }

    public AiChatResponse toDto(ObjectMapper mapper) {
        AiChatResponse dto = new AiChatResponse();
        dto.setId(this.id);
        dto.setObject(this.object);
        dto.setCreated(this.created);
        dto.setModel(this.model);
        if (this.choices != null) {
            dto.setChoices(this.choices.stream()
                .map(c -> c.toDto(mapper))
                .toList());
        }
        if (this.usage != null) {
            dto.setUsage(this.usage.toDto());
        }
        return dto;
    }

    public static class OpenAiChoice {

        private Integer index;
        private OpenAiMessage message;
        @JsonProperty("finish_reason")
        private String finishReason;

        public Integer getIndex() {
            return index;
        }

        public void setIndex(Integer index) {
            this.index = index;
        }

        public OpenAiMessage getMessage() {
            return message;
        }

        public void setMessage(OpenAiMessage message) {
            this.message = message;
        }

        public String getFinishReason() {
            return finishReason;
        }

        public void setFinishReason(String finishReason) {
            this.finishReason = finishReason;
        }

        public AiChatResponse.Choice toDto(ObjectMapper mapper) {
            AiChatResponse.Choice dto = new AiChatResponse.Choice();
            dto.setIndex(this.index);
            if (this.message != null) {
                dto.setMessage(this.message.toDto(mapper));
            }
            dto.setFinishReason(this.finishReason);
            return dto;
        }
    }

    public static class OpenAiUsage {

        @JsonProperty("prompt_tokens")
        private Integer promptTokens;
        @JsonProperty("completion_tokens")
        private Integer completionTokens;
        @JsonProperty("total_tokens")
        private Integer totalTokens;
        @JsonProperty("completion_tokens_details")
        private CompletionTokensDetails completionTokensDetails;

        public Integer getPromptTokens() {
            return promptTokens;
        }

        public void setPromptTokens(Integer promptTokens) {
            this.promptTokens = promptTokens;
        }

        public Integer getCompletionTokens() {
            return completionTokens;
        }

        public void setCompletionTokens(Integer completionTokens) {
            this.completionTokens = completionTokens;
        }

        public Integer getTotalTokens() {
            return totalTokens;
        }

        public void setTotalTokens(Integer totalTokens) {
            this.totalTokens = totalTokens;
        }

        public CompletionTokensDetails getCompletionTokensDetails() {
            return completionTokensDetails;
        }

        public void setCompletionTokensDetails(CompletionTokensDetails completionTokensDetails) {
            this.completionTokensDetails = completionTokensDetails;
        }

        public AiChatResponse.Usage toDto() {
            AiChatResponse.Usage dto = new AiChatResponse.Usage();
            dto.setPromptTokens(this.promptTokens);
            dto.setCompletionTokens(this.completionTokens);
            dto.setTotalTokens(this.totalTokens);
            if (this.completionTokensDetails != null) {
                dto.setCompletionTokensDetails(this.completionTokensDetails.toDto());
            }
            return dto;
        }

        public static class CompletionTokensDetails {

            @JsonProperty("reasoning_tokens")
            private Integer reasoningTokens;

            public Integer getReasoningTokens() {
                return reasoningTokens;
            }

            public void setReasoningTokens(Integer reasoningTokens) {
                this.reasoningTokens = reasoningTokens;
            }

            public AiChatResponse.Usage.CompletionTokensDetails toDto() {
                AiChatResponse.Usage.CompletionTokensDetails dto = new AiChatResponse.Usage.CompletionTokensDetails();
                dto.setReasoningTokens(this.reasoningTokens);
                return dto;
            }
        }
    }
}
