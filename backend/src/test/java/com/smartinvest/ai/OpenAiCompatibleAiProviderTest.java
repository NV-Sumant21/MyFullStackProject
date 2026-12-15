package com.smartinvest.ai;

import com.smartinvest.ai.config.AiProperties;
import com.smartinvest.ai.config.OpenAiChatRequest;
import com.smartinvest.ai.config.OpenAiChatResponse;
import com.smartinvest.ai.config.OpenAiMessage;
import com.smartinvest.ai.config.OpenAiToolCall;
import com.smartinvest.ai.config.OpenAiToolDefinition;
import com.smartinvest.ai.dto.AiChatRequest;
import com.smartinvest.ai.dto.AiChatResponse;
import com.smartinvest.ai.dto.AiMessage;
import com.smartinvest.ai.dto.AiToolCall;
import com.smartinvest.exception.AiProviderException;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.slf4j.LoggerFactory;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenAiCompatibleAiProviderTest {

    private AiProperties properties;
    private ObjectMapper objectMapper;
    private RestClient.Builder restClientBuilder;
    private MockRestServiceServer mockServer;
    private OpenAiCompatibleAiProvider provider;

    @BeforeEach
    void setUp() {
        properties = new AiProperties();
        properties.setProvider("groq");
        properties.setBaseUrl("https://api.groq.com/openai/v1");
        properties.setApiKey("test-api-key");
        properties.setModel("openai/gpt-oss-120b");
        properties.setConnectTimeout(java.time.Duration.ofSeconds(5));
        properties.setReadTimeout(java.time.Duration.ofSeconds(30));

        objectMapper = new ObjectMapper();
        restClientBuilder = RestClient.builder()
            .baseUrl(properties.getBaseUrl())
            .requestFactory(new SimpleClientHttpRequestFactory());
        mockServer = MockRestServiceServer.bindTo(restClientBuilder).build();
        provider = new OpenAiCompatibleAiProvider(properties, restClientBuilder, objectMapper);
    }

    private AiChatRequest createBasicRequest() {
        AiChatRequest request = new AiChatRequest();
        request.setModel("openai/gpt-oss-120b");
        AiMessage message = new AiMessage();
        message.setRole("user");
        message.setContent("Hello");
        request.setMessages(List.of(message));
        request.setTemperature(0.7);
        request.setMaxTokens(100);
        return request;
    }

    private String createSuccessResponse(String content) throws Exception {
        OpenAiChatResponse response = new OpenAiChatResponse();
        response.setId("chatcmpl-123");
        response.setObject("chat.completion");
        response.setCreated(System.currentTimeMillis() / 1000);
        response.setModel("openai/gpt-oss-120b");
        OpenAiChatResponse.OpenAiChoice choice = new OpenAiChatResponse.OpenAiChoice();
        choice.setIndex(0);
        OpenAiMessage message = new OpenAiMessage();
        message.setRole("assistant");
        message.setContent(content);
        choice.setMessage(message);
        choice.setFinishReason("stop");
        response.setChoices(List.of(choice));
        return objectMapper.writeValueAsString(response);
    }

    @Test
    void successfulTextResponse_returnsContent() throws Exception {
        String responseBody = createSuccessResponse("Hello! How can I help you?");
        
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andExpect(method(org.springframework.http.HttpMethod.POST))
            .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-api-key"))
            .andExpect(header(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        AiChatResponse response = provider.chat(createBasicRequest());

        assertNotNull(response);
        assertEquals(1, response.getChoices().size());
        assertEquals("Hello! How can I help you?", response.getChoices().get(0).getMessage().getContent());
        mockServer.verify();
    }

    @Test
    void toolCallWithValidJsonArguments_parsedToMap() throws Exception {
        OpenAiChatResponse response = new OpenAiChatResponse();
        response.setId("chatcmpl-123");
        response.setObject("chat.completion");
        response.setCreated(System.currentTimeMillis() / 1000);
        response.setModel("openai/gpt-oss-120b");
        OpenAiChatResponse.OpenAiChoice choice = new OpenAiChatResponse.OpenAiChoice();
        choice.setIndex(0);
        OpenAiMessage message = new OpenAiMessage();
        message.setRole("assistant");
        message.setContent(null);
        
        OpenAiToolCall toolCall = new OpenAiToolCall();
        toolCall.setId("call_123");
        toolCall.setType("function");
        OpenAiToolCall.Function function = new OpenAiToolCall.Function();
        function.setName("get_weather");
        function.setArguments("{\"location\":\"New York\",\"unit\":\"celsius\"}");
        toolCall.setFunction(function);
        message.setToolCalls(List.of(toolCall));
        
        choice.setMessage(message);
        choice.setFinishReason("tool_calls");
        response.setChoices(List.of(choice));
        
        String responseBody = objectMapper.writeValueAsString(response);

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        AiChatResponse result = provider.chat(createBasicRequest());

        assertNotNull(result);
        assertEquals(1, result.getChoices().size());
        assertEquals(1, result.getChoices().get(0).getMessage().getToolCalls().size());
        Map<String, Object> args = result.getChoices().get(0).getMessage().getToolCalls().get(0).getFunction().getArguments();
        assertEquals("New York", args.get("location"));
        assertEquals("celsius", args.get("unit"));
        mockServer.verify();
    }

    @Test
    void serialization_providerIndependentRequestWithMapArguments_wireRequestContainsJsonString() throws Exception {
        String responseBody = createSuccessResponse("OK");
        
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andExpect(content().string(Matchers.containsString("get_weather")))
            .andExpect(content().string(Matchers.containsString("location")))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        AiChatRequest request = createBasicRequest();
        AiMessage userMessage = new AiMessage();
        userMessage.setRole("user");
        userMessage.setContent("What's the weather?");
        request.setMessages(List.of(userMessage));
        
        com.smartinvest.ai.dto.AiToolDefinition tool = new com.smartinvest.ai.dto.AiToolDefinition();
        tool.setType("function");
        com.smartinvest.ai.dto.AiToolDefinition.Function fn = new com.smartinvest.ai.dto.AiToolDefinition.Function();
        fn.setName("get_weather");
        fn.setDescription("Get weather");
        fn.setParameters(Map.of("type", "object", "properties", Map.of("location", Map.of("type", "string"))));
        tool.setFunction(fn);
        request.setTools(List.of(tool));

        provider.chat(request);
        mockServer.verify();
    }

    @Test
    void malformedArgumentsString_throwsMalformedArgumentsError() throws Exception {
        OpenAiChatResponse response = new OpenAiChatResponse();
        response.setId("chatcmpl-123");
        response.setObject("chat.completion");
        response.setCreated(System.currentTimeMillis() / 1000);
        response.setModel("openai/gpt-oss-120b");
        OpenAiChatResponse.OpenAiChoice choice = new OpenAiChatResponse.OpenAiChoice();
        choice.setIndex(0);
        OpenAiMessage message = new OpenAiMessage();
        message.setRole("assistant");
        message.setContent(null);
        
        OpenAiToolCall toolCall = new OpenAiToolCall();
        toolCall.setId("call_123");
        toolCall.setType("function");
        OpenAiToolCall.Function function = new OpenAiToolCall.Function();
        function.setName("get_weather");
        function.setArguments("not valid json");
        toolCall.setFunction(function);
        message.setToolCalls(List.of(toolCall));
        
        choice.setMessage(message);
        choice.setFinishReason("tool_calls");
        response.setChoices(List.of(choice));
        
        String responseBody = objectMapper.writeValueAsString(response);

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("malformed_arguments", ex.getCode());
        mockServer.verify();
    }

    @Test
    void http401_throwsAuthenticationError() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("authentication_error", ex.getCode());
        mockServer.verify();
    }

    @Test
    void http403_throwsAuthenticationError() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.FORBIDDEN));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("authentication_error", ex.getCode());
        mockServer.verify();
    }

    @Test
    void http400_throwsInvalidRequestError_noBodyEchoed() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("invalid_request_error", ex.getCode());
        assertEquals("Bad request", ex.getMessage());
        mockServer.verify();
    }

    @Test
    void http400WithJsonErrorBody_preservesProviderDetailsInDiagnostic_messageRemainsGeneric() throws Exception {
        String errorBody = "{\"error\":{\"message\":\"messages[0]: missing required field content\","
            + "\"type\":\"invalid_request_error\",\"code\":\"invalid_request_error\"}}";

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body(errorBody));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("invalid_request_error", ex.getCode());
        assertEquals("Bad request", ex.getMessage());
        assertNotNull(ex.getProviderErrorDetails());
        assertTrue(ex.getProviderErrorDetails().contains("providerStatus=400"));
        assertTrue(ex.getProviderErrorDetails().contains("providerErrorCode=invalid_request_error"));
        assertTrue(ex.getProviderErrorDetails().contains("providerErrorType=invalid_request_error"));
        assertTrue(ex.getProviderErrorDetails().contains("providerErrorMessage=messages[0]: missing required field content"));
        assertFalse(ex.getProviderErrorDetails().contains("test-api-key"));
        mockServer.verify();
    }

    @Test
    void http400WithEmptyBody_diagnosticIndicatesEmpty_messageRemainsGeneric() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body(""));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("invalid_request_error", ex.getCode());
        assertEquals("Bad request", ex.getMessage());
        assertNotNull(ex.getProviderErrorDetails());
        assertTrue(ex.getProviderErrorDetails().contains("providerStatus=400"));
        assertTrue(ex.getProviderErrorDetails().contains("providerErrorBody=<empty>"));
        mockServer.verify();
    }

    @Test
    void http400WithMalformedJson_preservesRawBodyInDiagnostic_messageRemainsGeneric() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("not-valid-json{"));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("invalid_request_error", ex.getCode());
        assertEquals("Bad request", ex.getMessage());
        assertNotNull(ex.getProviderErrorDetails());
        assertTrue(ex.getProviderErrorDetails().contains("providerStatus=400"));
        assertTrue(ex.getProviderErrorDetails().contains("providerErrorBody=not-valid-json{"));
        mockServer.verify();
    }

    @Test
    void providerApiKey_neverIncludedInDiagnostic() throws Exception {
        String errorBody = "{\"error\":{\"message\":\"rejected key test-api-key\","
            + "\"type\":\"invalid_request_error\",\"code\":\"invalid_request_error\"}}";

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body(errorBody));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("Bad request", ex.getMessage());
        assertNotNull(ex.getProviderErrorDetails());
        assertFalse(ex.getProviderErrorDetails().contains("test-api-key"));
        assertTrue(ex.getProviderErrorDetails().contains("[redacted]"));
        assertFalse(ex.getMessage().contains("test-api-key"));
        mockServer.verify();
    }

    @Test
    void http400WithOversizedBody_diagnosticTruncatedToAbout2Kb() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.BAD_REQUEST).contentType(MediaType.APPLICATION_JSON).body("x".repeat(5000)));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("Bad request", ex.getMessage());
        assertNotNull(ex.getProviderErrorDetails());
        assertTrue(ex.getProviderErrorDetails().length() <= 2100,
            "diagnostic should be capped at about 2 KB, was " + ex.getProviderErrorDetails().length());
        mockServer.verify();
    }

    @Test
    void http500WithJsonErrorBody_preservesProviderDetailsInDiagnostic() throws Exception {
        String errorBody = "{\"error\":{\"message\":\"internal provider failure\","
            + "\"type\":\"server_error\",\"code\":\"internal_error\"}}";

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR).contentType(MediaType.APPLICATION_JSON).body(errorBody));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("server_error", ex.getCode());
        assertEquals("Server error 500", ex.getMessage());
        assertNotNull(ex.getProviderErrorDetails());
        assertTrue(ex.getProviderErrorDetails().contains("providerStatus=500"));
        assertTrue(ex.getProviderErrorDetails().contains("providerErrorCode=internal_error"));
        assertTrue(ex.getProviderErrorDetails().contains("providerErrorMessage=internal provider failure"));
        mockServer.verify();
    }

    @Test
    void http429_throwsRateLimitError() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("rate_limit_error", ex.getCode());
        assertNull(ex.getRetryAfter());
        mockServer.verify();
    }

    @Test
    void http429WithZeroRetryAfter_retriesOnceAndSucceeds() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "0"));
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(createSuccessResponse("Recovered"), MediaType.APPLICATION_JSON));

        AiChatResponse response = provider.chat(createBasicRequest());

        assertEquals("Recovered", response.getChoices().get(0).getMessage().getContent());
        mockServer.verify();
    }

    @Test
    void http429Twice_throwsRateLimitErrorAfterExactlyTwoRequests() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "0"));
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "0"));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));

        assertEquals("rate_limit_error", ex.getCode());
        assertEquals(java.time.Duration.ZERO, ex.getRetryAfter());
        mockServer.verify();
    }

    @Test
    void http429WithLongRetryAfter_throwsImmediatelyWithoutRetry() {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "120"));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));

        assertEquals("rate_limit_error", ex.getCode());
        assertEquals(java.time.Duration.ofSeconds(120), ex.getRetryAfter());
        mockServer.verify();
    }

    @Test
    void http429WithoutTimingInformation_throwsImmediatelyWithoutRetry() {
        String body = "{\"error\":{\"message\":\"Rate limit reached\",\"type\":\"rate_limit_error\"}}";
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).contentType(MediaType.APPLICATION_JSON).body(body));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));

        assertEquals("rate_limit_error", ex.getCode());
        assertNull(ex.getRetryAfter());
        mockServer.verify();
    }

    @Test
    void http429WithBodyRetryDuration_retriesOnceAndSucceeds() throws Exception {
        String body = "{\"error\":{\"message\":\"Rate limit reached. Please try again in 1.5s.\",\"type\":\"rate_limit_error\"}}";
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).contentType(MediaType.APPLICATION_JSON).body(body));
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(createSuccessResponse("Recovered from body wait"), MediaType.APPLICATION_JSON));

        AiChatResponse response = provider.chat(createBasicRequest());

        assertEquals("Recovered from body wait", response.getChoices().get(0).getMessage().getContent());
        mockServer.verify();
    }

    @Test
    void http429WithCompositeBodyDurationOverGate_throwsWithoutRetry() {
        String body = "{\"error\":{\"message\":\"Rate limit reached. Please try again in 6m50.832s.\",\"type\":\"rate_limit_error\"}}";
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).contentType(MediaType.APPLICATION_JSON).body(body));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));

        assertEquals("rate_limit_error", ex.getCode());
        assertEquals(java.time.Duration.ofMillis(410_832), ex.getRetryAfter());
        mockServer.verify();
    }

    @Test
    void http429WithUnparseableRetryAfterHeader_fallsBackToBodyDuration() throws Exception {
        String body = "{\"error\":{\"message\":\"Rate limit reached. Please try again in 0s.\",\"type\":\"rate_limit_error\"}}";
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).header("Retry-After", "soon")
                .contentType(MediaType.APPLICATION_JSON).body(body));
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(createSuccessResponse("Recovered via fallback"), MediaType.APPLICATION_JSON));

        AiChatResponse response = provider.chat(createBasicRequest());

        assertEquals("Recovered via fallback", response.getChoices().get(0).getMessage().getContent());
        mockServer.verify();
    }

    @Test
    void http429WithUnparseableHeaderAndNoBodyDuration_fallsBackToResetHeaders() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                .header("Retry-After", "soon")
                .header("x-ratelimit-remaining-tokens", "0")
                .header("x-ratelimit-reset-tokens", "0s"));
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(createSuccessResponse("Recovered via reset header"), MediaType.APPLICATION_JSON));

        AiChatResponse response = provider.chat(createBasicRequest());

        assertEquals("Recovered via reset header", response.getChoices().get(0).getMessage().getContent());
        mockServer.verify();
    }

    @Test
    void http429WithResetHeaderButRemainingTokensAvailable_throwsWithoutRetry() {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                .header("x-ratelimit-remaining-tokens", "5000")
                .header("x-ratelimit-reset-tokens", "0s"));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));

        assertEquals("rate_limit_error", ex.getCode());
        assertNull(ex.getRetryAfter());
        mockServer.verify();
    }

    @Test
    void http500_throwsServerError() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR));

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("server_error", ex.getCode());
        mockServer.verify();
    }

    @Test
    void timeout_throwsTimeoutError() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(request -> {
                throw new org.springframework.web.client.ResourceAccessException("Connection timed out");
            });

        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        assertEquals("timeout_error", ex.getCode());
        mockServer.verify();
    }

    @Test
    void missingOrPlaceholderApiKey_throwsConfigurationError_noStartupFailure() throws Exception {
        // Test with empty API key - create a new provider with modified properties
        AiProperties emptyKeyProperties = new AiProperties();
        emptyKeyProperties.setProvider("groq");
        emptyKeyProperties.setBaseUrl("https://api.groq.com/openai/v1");
        emptyKeyProperties.setApiKey("");
        emptyKeyProperties.setModel("openai/gpt-oss-120b");
        emptyKeyProperties.setConnectTimeout(java.time.Duration.ofSeconds(5));
        emptyKeyProperties.setReadTimeout(java.time.Duration.ofSeconds(30));
        
        OpenAiCompatibleAiProvider providerWithEmptyKey = new OpenAiCompatibleAiProvider(emptyKeyProperties, RestClient.builder(), objectMapper);
        
        AiProviderException ex = assertThrows(AiProviderException.class, () -> providerWithEmptyKey.chat(createBasicRequest()));
        assertEquals("configuration_error", ex.getCode());
        assertTrue(ex.getMessage().contains("AI_API_KEY is not configured"));

        // Test with placeholder API key
        AiProperties placeholderProperties = new AiProperties();
        placeholderProperties.setProvider("groq");
        placeholderProperties.setBaseUrl("https://api.groq.com/openai/v1");
        placeholderProperties.setApiKey("replace-with-your-groq-api-key");
        placeholderProperties.setModel("openai/gpt-oss-120b");
        placeholderProperties.setConnectTimeout(java.time.Duration.ofSeconds(5));
        placeholderProperties.setReadTimeout(java.time.Duration.ofSeconds(30));
        
        OpenAiCompatibleAiProvider providerWithPlaceholder = new OpenAiCompatibleAiProvider(placeholderProperties, RestClient.builder(), objectMapper);
        
        AiProviderException ex2 = assertThrows(AiProviderException.class, () -> providerWithPlaceholder.chat(createBasicRequest()));
        assertEquals("configuration_error", ex2.getCode());
    }

    @Test
    void chatUsesConfiguredModelWhenRequestModelIsNull() throws Exception {
        properties.setModel("configured-test-model");
        AiChatRequest request = createBasicRequest();
        request.setModel(null);

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andExpect(content().string(Matchers.containsString("\"model\":\"configured-test-model\"")))
            .andRespond(withSuccess(createSuccessResponse("OK"), MediaType.APPLICATION_JSON));

        provider.chat(request);

        assertNull(request.getModel());
        mockServer.verify();
    }

    @Test
    void chatUsesConfiguredModelWhenRequestModelIsBlank() throws Exception {
        properties.setModel("configured-test-model");
        AiChatRequest request = createBasicRequest();
        request.setModel("   ");

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andExpect(content().string(Matchers.containsString("\"model\":\"configured-test-model\"")))
            .andRespond(withSuccess(createSuccessResponse("OK"), MediaType.APPLICATION_JSON));

        provider.chat(request);

        assertEquals("   ", request.getModel());
        mockServer.verify();
    }

    @Test
    void chatPreservesExplicitRequestModel() throws Exception {
        properties.setModel("configured-test-model");
        AiChatRequest request = createBasicRequest();
        request.setModel("explicit-test-model");

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andExpect(content().string(Matchers.containsString("\"model\":\"explicit-test-model\"")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("configured-test-model"))))
            .andRespond(withSuccess(createSuccessResponse("OK"), MediaType.APPLICATION_JSON));

        provider.chat(request);

        assertEquals("explicit-test-model", request.getModel());
        mockServer.verify();
    }

    @Test
    void missingConfiguredAndRequestModelThrowsConfigurationError() throws Exception {
        AiChatRequest request = createBasicRequest();
        request.setModel(null);

        properties.setModel(null);
        AiProviderException ex = assertThrows(AiProviderException.class, () -> provider.chat(request));
        assertEquals("configuration_error", ex.getCode());
        assertTrue(ex.getMessage().contains("AI_MODEL is not configured"));
        assertNull(request.getModel());

        properties.setModel("   ");
        request.setModel("   ");
        AiProviderException ex2 = assertThrows(AiProviderException.class, () -> provider.chat(request));
        assertEquals("configuration_error", ex2.getCode());
        assertEquals("   ", request.getModel());

        mockServer.verify();
    }

    @Test
    void systemAndUserMessages_omitNullNameToolCallsAndToolCallId() throws Exception {
        AiMessage systemDto = new AiMessage();
        systemDto.setRole("system");
        systemDto.setContent("You are a helpful assistant.");
        AiMessage userDto = new AiMessage();
        userDto.setRole("user");
        userDto.setContent("Hello");

        AiChatRequest dto = new AiChatRequest();
        dto.setModel("openai/gpt-oss-120b");
        dto.setMessages(List.of(systemDto, userDto));

        OpenAiChatRequest wire = OpenAiChatRequest.fromDto(dto, objectMapper);
        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(wire));

        for (int i = 0; i < 2; i++) {
            JsonNode message = json.get("messages").get(i);
            assertFalse(message.has("name"), "messages." + i + " must omit null name: " + message);
            assertFalse(message.has("tool_calls"), "messages." + i + " must omit null tool_calls: " + message);
            assertFalse(message.has("tool_call_id"), "messages." + i + " must omit null tool_call_id: " + message);
        }
        assertEquals("system", json.get("messages").get(0).get("role").asText());
        assertEquals("You are a helpful assistant.", json.get("messages").get(0).get("content").asText());
        assertEquals("user", json.get("messages").get(1).get("role").asText());
        assertFalse(json.has("tools"));
        assertFalse(json.has("tool_choice"));
    }

    @Test
    void providerRequestWithSystemMessage_doesNotSendExplicitNullName() throws Exception {
        AiMessage system = new AiMessage();
        system.setRole("system");
        system.setContent("System instructions");
        AiMessage user = new AiMessage();
        user.setRole("user");
        user.setContent("Hello");

        AiChatRequest request = createBasicRequest();
        request.setMessages(List.of(system, user));

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andExpect(content().string(Matchers.containsString("\"role\":\"system\"")))
            .andExpect(content().string(Matchers.not(Matchers.containsString("\"name\":"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("\"tool_calls\":"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("\"tool_call_id\":"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("\"tools\":"))))
            .andExpect(content().string(Matchers.not(Matchers.containsString("\"tool_choice\":"))))
            .andRespond(withSuccess(createSuccessResponse("OK"), MediaType.APPLICATION_JSON));

        provider.chat(request);
        mockServer.verify();
    }

    @Test
    void assistantMessageWithToolCalls_omitsNullOptionalFieldsAndPreservesValidArguments() throws Exception {
        OpenAiToolCall toolCall = new OpenAiToolCall();
        toolCall.setId("call_123");
        toolCall.setType("function");
        OpenAiToolCall.Function function = new OpenAiToolCall.Function();
        function.setName("get_weather");
        function.setArguments("{\"location\":\"New York\"}");
        toolCall.setFunction(function);

        OpenAiMessage assistant = new OpenAiMessage();
        assistant.setRole("assistant");
        assistant.setContent(null);
        assistant.setToolCalls(List.of(toolCall));

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(assistant));

        assertFalse(json.has("content"));
        assertFalse(json.has("name"));
        assertFalse(json.has("tool_call_id"));
        JsonNode fn = json.get("tool_calls").get(0).get("function");
        assertEquals("call_123", json.get("tool_calls").get(0).get("id").asText());
        assertEquals("function", json.get("tool_calls").get(0).get("type").asText());
        assertEquals("get_weather", fn.get("name").asText());
        assertEquals("{\"location\":\"New York\"}", fn.get("arguments").asText());
    }

    @Test
    void toolMessage_omitsNullToolCallsAndPreservesNameAndToolCallId() throws Exception {
        OpenAiMessage toolMessage = new OpenAiMessage();
        toolMessage.setRole("tool");
        toolMessage.setContent("{\"result\":\"ok\"}");
        toolMessage.setToolCallId("call_123");
        toolMessage.setName("get_weather");

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(toolMessage));

        assertFalse(json.has("tool_calls"));
        assertEquals("tool", json.get("role").asText());
        assertEquals("{\"result\":\"ok\"}", json.get("content").asText());
        assertEquals("call_123", json.get("tool_call_id").asText());
        assertEquals("get_weather", json.get("name").asText());
    }

    @Test
    void emptyOrMissingToolCallArguments_serializeAsEmptyJsonObject() throws Exception {
        AiToolCall.Function nullArgsDto = new AiToolCall.Function();
        nullArgsDto.setName("listOpportunities");
        nullArgsDto.setArguments(null);

        AiToolCall.Function emptyArgsDto = new AiToolCall.Function();
        emptyArgsDto.setName("listOpportunities");
        emptyArgsDto.setArguments(Map.of());

        JsonNode nullArgsJson = objectMapper.readTree(objectMapper.writeValueAsString(
            OpenAiToolCall.Function.fromDto(nullArgsDto, objectMapper)));
        assertEquals("{}", nullArgsJson.get("arguments").asText());

        JsonNode emptyArgsJson = objectMapper.readTree(objectMapper.writeValueAsString(
            OpenAiToolCall.Function.fromDto(emptyArgsDto, objectMapper)));
        assertEquals("{}", emptyArgsJson.get("arguments").asText());

        OpenAiToolCall.Function directWireFunction = new OpenAiToolCall.Function();
        directWireFunction.setName("listOpportunities");
        JsonNode directJson = objectMapper.readTree(objectMapper.writeValueAsString(directWireFunction));
        assertEquals("{}", directJson.get("arguments").asText());

        AiToolCall.Function validDto = new AiToolCall.Function();
        validDto.setName("get_weather");
        validDto.setArguments(Map.of("location", "New York"));
        JsonNode validJson = objectMapper.readTree(objectMapper.writeValueAsString(
            OpenAiToolCall.Function.fromDto(validDto, objectMapper)));
        assertEquals("{\"location\":\"New York\"}", validJson.get("arguments").asText());
    }

    @Test
    void nonNullRequestAndToolDefinitionFields_remainSerialized() throws Exception {
        OpenAiToolDefinition tool = new OpenAiToolDefinition();
        tool.setType("function");
        OpenAiToolDefinition.Function toolFunction = new OpenAiToolDefinition.Function();
        toolFunction.setName("get_weather");
        toolFunction.setDescription("Get weather");
        toolFunction.setParameters(Map.of("type", "object",
            "properties", Map.of("location", Map.of("type", "string"))));
        tool.setFunction(toolFunction);

        OpenAiToolDefinition sparseTool = new OpenAiToolDefinition();
        sparseTool.setType("function");
        OpenAiToolDefinition.Function sparseFunction = new OpenAiToolDefinition.Function();
        sparseFunction.setName("listOpportunities");
        sparseTool.setFunction(sparseFunction);

        OpenAiChatRequest wire = new OpenAiChatRequest();
        wire.setModel("test-model");
        wire.setMessages(List.of());
        wire.setTools(List.of(tool));
        wire.setToolChoice("auto");
        wire.setTemperature(0.7);
        wire.setMaxTokens(100);

        JsonNode json = objectMapper.readTree(objectMapper.writeValueAsString(wire));
        assertEquals("test-model", json.get("model").asText());
        assertEquals("auto", json.get("tool_choice").asText());
        assertEquals(0.7, json.get("temperature").asDouble());
        assertEquals(100, json.get("max_tokens").asInt());
        JsonNode fn = json.get("tools").get(0).get("function");
        assertEquals("get_weather", fn.get("name").asText());
        assertEquals("Get weather", fn.get("description").asText());
        assertEquals("object", fn.get("parameters").get("type").asText());

        JsonNode sparseJson = objectMapper.readTree(objectMapper.writeValueAsString(sparseTool));
        assertFalse(sparseJson.get("function").has("description"));
        assertFalse(sparseJson.get("function").has("parameters"));
        assertEquals("listOpportunities", sparseJson.get("function").get("name").asText());
    }

    @Test
    void nonHttpTimeout_logsTimeoutClassificationAndNoApiKey() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(request -> {
                throw new org.springframework.web.client.ResourceAccessException("Connection timed out");
            });

        ListAppender<ILoggingEvent> appender = attachProviderLogAppender();
        AiProviderException ex;
        try {
            ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        } finally {
            detachProviderLogAppender(appender);
        }

        assertEquals("timeout_error", ex.getCode());
        assertEquals("AI provider request timed out", ex.getMessage());
        String logs = joinedLogMessages(appender);
        assertTrue(logs.contains("AI provider non-HTTP failure: code=timeout_error causeType=ResourceAccessException"), logs);
        assertFalse(logs.contains("test-api-key"), logs);
        mockServer.verify();
    }

    @Test
    void nonHttpConnectionFailure_logsApiErrorClassificationAndNoApiKey() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(request -> {
                throw new org.springframework.web.client.ResourceAccessException("Connection refused");
            });

        ListAppender<ILoggingEvent> appender = attachProviderLogAppender();
        AiProviderException ex;
        try {
            ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        } finally {
            detachProviderLogAppender(appender);
        }

        assertEquals("api_error", ex.getCode());
        assertEquals("AI provider connection failed", ex.getMessage());
        String logs = joinedLogMessages(appender);
        assertTrue(logs.contains("AI provider non-HTTP failure: code=api_error causeType=ResourceAccessException"), logs);
        assertFalse(logs.contains("test-api-key"), logs);
        mockServer.verify();
    }

    @Test
    void nonHttpRestClientFailure_logsApiErrorClassificationAndNoApiKey() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(request -> {
                throw new RestClientException("boom");
            });

        ListAppender<ILoggingEvent> appender = attachProviderLogAppender();
        AiProviderException ex;
        try {
            ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        } finally {
            detachProviderLogAppender(appender);
        }

        assertEquals("api_error", ex.getCode());
        assertEquals("AI provider request failed", ex.getMessage());
        String logs = joinedLogMessages(appender);
        assertTrue(logs.contains("AI provider non-HTTP failure: code=api_error causeType=RestClientException"), logs);
        assertFalse(logs.contains("test-api-key"), logs);
        mockServer.verify();
    }

    @Test
    void nonHttpGenericFailure_logsMalformedResponseClassificationAndNoApiKey() throws Exception {
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(request -> {
                throw new IllegalStateException("boom");
            });

        ListAppender<ILoggingEvent> appender = attachProviderLogAppender();
        AiProviderException ex;
        try {
            ex = assertThrows(AiProviderException.class, () -> provider.chat(createBasicRequest()));
        } finally {
            detachProviderLogAppender(appender);
        }

        assertEquals("malformed_response", ex.getCode());
        assertEquals("Malformed AI provider response", ex.getMessage());
        String logs = joinedLogMessages(appender);
        assertTrue(logs.contains("AI provider non-HTTP failure: code=malformed_response causeType=IllegalStateException"), logs);
        assertFalse(logs.contains("test-api-key"), logs);
        mockServer.verify();
    }

    @Test
    void reasoningTokens_deserializedAndMappedInUsage() throws Exception {
        String responseBody = "{\"id\":\"chatcmpl-1\",\"object\":\"chat.completion\",\"created\":0,\"model\":\"test-model\","
            + "\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"OK\"},\"finish_reason\":\"stop\"}],"
            + "\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":20,\"total_tokens\":30,"
            + "\"completion_tokens_details\":{\"reasoning_tokens\":15}}}";

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        AiChatResponse result = provider.chat(createBasicRequest());

        assertNotNull(result.getUsage());
        assertEquals(10, result.getUsage().getPromptTokens());
        assertEquals(20, result.getUsage().getCompletionTokens());
        assertEquals(30, result.getUsage().getTotalTokens());
        assertNotNull(result.getUsage().getCompletionTokensDetails());
        assertEquals(15, result.getUsage().getCompletionTokensDetails().getReasoningTokens());
        mockServer.verify();
    }

    @Test
    void usageWithoutCompletionTokensDetailsOrUsage_mapsNullSafely() throws Exception {
        String withoutDetails = "{\"id\":\"chatcmpl-1\",\"object\":\"chat.completion\",\"created\":0,\"model\":\"test-model\","
            + "\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"OK\"},\"finish_reason\":\"stop\"}],"
            + "\"usage\":{\"prompt_tokens\":10,\"completion_tokens\":20,\"total_tokens\":30}}";
        String withoutUsage = "{\"id\":\"chatcmpl-2\",\"object\":\"chat.completion\",\"created\":0,\"model\":\"test-model\","
            + "\"choices\":[{\"index\":0,\"message\":{\"role\":\"assistant\",\"content\":\"OK\"},\"finish_reason\":\"stop\"}]}";

        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(withoutDetails, MediaType.APPLICATION_JSON));
        mockServer.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
            .andRespond(withSuccess(withoutUsage, MediaType.APPLICATION_JSON));

        AiChatResponse first = provider.chat(createBasicRequest());
        assertNotNull(first.getUsage());
        assertEquals(10, first.getUsage().getPromptTokens());
        assertNull(first.getUsage().getCompletionTokensDetails());

        AiChatResponse second = provider.chat(createBasicRequest());
        assertNull(second.getUsage());
        mockServer.verify();
    }

    private ListAppender<ILoggingEvent> attachProviderLogAppender() {
        Logger logger = (Logger) LoggerFactory.getLogger(OpenAiCompatibleAiProvider.class);
        ListAppender<ILoggingEvent> appender = new ListAppender<>();
        appender.start();
        logger.addAppender(appender);
        return appender;
    }

    private void detachProviderLogAppender(ListAppender<ILoggingEvent> appender) {
        Logger logger = (Logger) LoggerFactory.getLogger(OpenAiCompatibleAiProvider.class);
        logger.detachAppender(appender);
        appender.stop();
    }

    private String joinedLogMessages(ListAppender<ILoggingEvent> appender) {
        StringBuilder builder = new StringBuilder();
        for (ILoggingEvent event : appender.list) {
            builder.append(event.getFormattedMessage()).append('\n');
        }
        return builder.toString();
    }
}