package com.smartinvest.ai;

import com.smartinvest.ai.config.OpenAiChatRequest;
import com.smartinvest.ai.config.OpenAiChatResponse;
import com.smartinvest.ai.config.AiProperties;
import com.smartinvest.ai.dto.AiChatRequest;
import com.smartinvest.ai.dto.AiChatResponse;
import com.smartinvest.exception.AiProviderException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class OpenAiCompatibleAiProvider implements AiProvider {

    private static final Logger logger = LoggerFactory.getLogger(OpenAiCompatibleAiProvider.class);
    private static final int MAX_ERROR_BODY_BYTES = 2048;
    private static final String PLACEHOLDER_API_KEY = "replace-with-your-groq-api-key";
    private static final int MAX_PROVIDER_ATTEMPTS = 2;
    private static final Duration MAX_ACCEPTABLE_WAIT = Duration.ofSeconds(30);
    private static final Pattern BODY_RETRY_PATTERN =
        Pattern.compile("Please try again in (?:(\\d+)m)?(\\d+(?:\\.\\d+)?s)");
    private static final Pattern HEADER_DURATION_PATTERN =
        Pattern.compile("^(?:(\\d+)h)?(?:(\\d+)m)?(?:(\\d+(?:\\.\\d+)?)s)?$");

    private final AiProperties properties;
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public OpenAiCompatibleAiProvider(AiProperties properties, RestClient.Builder builder, ObjectMapper objectMapper) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restClient = builder
            .baseUrl(properties.getBaseUrl())
            .defaultHeader("Content-Type", "application/json")
            .build();
    }

    @Override
    public AiChatResponse chat(AiChatRequest request) {
        validateApiKey();

        for (int attempt = 0; attempt < MAX_PROVIDER_ATTEMPTS; attempt++) {
            try {
                OpenAiChatRequest wireRequest = OpenAiChatRequest.fromDto(request, objectMapper);
                wireRequest.setModel(resolveModel(request.getModel()));
                OpenAiChatResponse wireResponse = restClient.post()
                    .uri("/chat/completions")
                    .header("Authorization", "Bearer " + properties.getApiKey())
                    .body(wireRequest)
                    .retrieve()
                    .onStatus(HttpStatusCode::is4xxClientError, this::handleClientError)
                    .onStatus(HttpStatusCode::is5xxServerError, this::handleServerError)
                    .body(OpenAiChatResponse.class);
                return wireResponse.toDto(objectMapper);
            } catch (AiProviderException ex) {
                if (attempt == 0 && shouldRetryOnce(ex)) {
                    try {
                        Thread.sleep(ex.getRetryAfter().toMillis());
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                        throw ex;
                    }
                    continue;
                }
                throw ex;
            } catch (ResourceAccessException ex) {
                String message = ex.getMessage() != null ? ex.getMessage().toLowerCase() : "";
                if (message.contains("timeout") || message.contains("timed out")) {
                    logger.warn("AI provider non-HTTP failure: code=timeout_error causeType={}", ex.getClass().getSimpleName());
                    throw new AiProviderException("timeout_error", "AI provider request timed out", ex);
                }
                logger.warn("AI provider non-HTTP failure: code=api_error causeType={}", ex.getClass().getSimpleName());
                throw new AiProviderException("api_error", "AI provider connection failed", ex);
            } catch (RestClientException ex) {
                logger.warn("AI provider non-HTTP failure: code=api_error causeType={}", ex.getClass().getSimpleName());
                throw new AiProviderException("api_error", "AI provider request failed", ex);
            } catch (Exception ex) {
                logger.warn("AI provider non-HTTP failure: code=malformed_response causeType={}", ex.getClass().getSimpleName());
                throw new AiProviderException("malformed_response", "Malformed AI provider response", ex);
            }
        }
        throw new AiProviderException("api_error", "AI provider request failed");
    }

    private static boolean shouldRetryOnce(AiProviderException ex) {
        if (!"rate_limit_error".equals(ex.getCode())) {
            return false;
        }
        Duration retryAfter = ex.getRetryAfter();
        return retryAfter != null && !retryAfter.isNegative()
            && retryAfter.compareTo(MAX_ACCEPTABLE_WAIT) <= 0;
    }

    private void validateApiKey() {
        String key = properties.getApiKey();
        if (key == null || key.isEmpty() || PLACEHOLDER_API_KEY.equals(key)) {
            throw new AiProviderException("configuration_error",
                "AI_API_KEY is not configured. Set the AI_API_KEY environment variable before using the AI provider.");
        }
    }

    private String resolveModel(String requestedModel) {
        if (requestedModel != null && !requestedModel.isBlank()) {
            return requestedModel;
        }
        String configuredModel = properties.getModel();
        if (configuredModel == null || configuredModel.isBlank()) {
            throw new AiProviderException("configuration_error",
                "AI_MODEL is not configured. Set the AI_MODEL environment variable before using the AI provider.");
        }
        return configuredModel;
    }

    private void handleClientError(HttpRequest request, ClientHttpResponse response) throws IOException {
        int statusCode = response.getStatusCode().value();
        String diagnostic = buildProviderErrorDiagnostic(statusCode, response);
        Duration retryAfter = null;
        if (statusCode == 429) {
            retryAfter = parseRetryAfter(response, diagnostic);
            diagnostic = redactApiKey(diagnostic
                + " retryAfter=" + retryAfter
                + " retryAfterHeader=" + headerOrNull(response, "Retry-After")
                + " resetTokens=" + headerOrNull(response, "x-ratelimit-reset-tokens")
                + " resetRequests=" + headerOrNull(response, "x-ratelimit-reset-requests")
                + " remainingTokens=" + headerOrNull(response, "x-ratelimit-remaining-tokens")
                + " remainingRequests=" + headerOrNull(response, "x-ratelimit-remaining-requests"));
        }
        logger.warn("AI provider HTTP error: {}", diagnostic);

        switch (statusCode) {
            case 401:
                throw new AiProviderException("authentication_error", "Invalid or missing API key", diagnostic);
            case 403:
                throw new AiProviderException("authentication_error", "Access forbidden", diagnostic);
            case 429:
                throw new AiProviderException("rate_limit_error", "Rate limit exceeded", diagnostic, null, retryAfter);
            case 408:
                throw new AiProviderException("timeout_error", "Request timed out", diagnostic);
            case 400:
                throw new AiProviderException("invalid_request_error", "Bad request", diagnostic);
            default:
                throw new AiProviderException("client_error", "Client error " + statusCode, diagnostic);
        }
    }

    private void handleServerError(HttpRequest request, ClientHttpResponse response) throws IOException {
        int statusCode = response.getStatusCode().value();
        String diagnostic = buildProviderErrorDiagnostic(statusCode, response);
        logger.warn("AI provider HTTP error: {}", diagnostic);
        throw new AiProviderException("server_error", "Server error " + statusCode, diagnostic);
    }

    /**
     * Parses the wait before a safe retry from a 429 response. Sources are
     * tried in priority order and each source is skipped when absent or
     * unparseable, falling through to the next reliable source:
     * Retry-After header, error-body message, then rate-limit reset headers
     * for dimensions whose remaining count is zero. Null means unknown.
     */
    private Duration parseRetryAfter(ClientHttpResponse response, String diagnostic) {
        Duration retryAfter = parseRetryAfterHeader(headerOrNull(response, "Retry-After"));
        if (retryAfter != null) {
            return retryAfter;
        }
        retryAfter = parseBodyRetryDuration(diagnostic);
        if (retryAfter != null) {
            return retryAfter;
        }
        return parseResetHeaderDuration(response);
    }

    private static String headerOrNull(ClientHttpResponse response, String name) {
        try {
            String value = response.getHeaders().getFirst(name);
            return value == null ? "null" : value;
        } catch (Exception ex) {
            return "null";
        }
    }

    private static Duration parseRetryAfterHeader(String raw) {
        if (raw == null || raw.isBlank() || "null".equals(raw.trim())) {
            return null;
        }
        try {
            double seconds = Double.parseDouble(raw.trim());
            if (seconds < 0 || Double.isNaN(seconds) || Double.isInfinite(seconds)) {
                return null;
            }
            return Duration.ofMillis(Math.round(seconds * 1000));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Duration parseBodyRetryDuration(String text) {
        if (text == null) {
            return null;
        }
        Matcher matcher = BODY_RETRY_PATTERN.matcher(text);
        if (!matcher.find()) {
            return null;
        }
        try {
            long minutes = matcher.group(1) == null ? 0 : Long.parseLong(matcher.group(1));
            double seconds = Double.parseDouble(matcher.group(2).replace("s", ""));
            return Duration.ofMillis(minutes * 60_000 + Math.round(seconds * 1000));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Duration parseResetHeaderDuration(ClientHttpResponse response) {
        Duration tokens = resetDurationIfRemainingZero(response,
            "x-ratelimit-remaining-tokens", "x-ratelimit-reset-tokens");
        Duration requests = resetDurationIfRemainingZero(response,
            "x-ratelimit-remaining-requests", "x-ratelimit-reset-requests");
        if (tokens == null) {
            return requests;
        }
        if (requests == null) {
            return tokens;
        }
        return tokens.compareTo(requests) >= 0 ? tokens : requests;
    }

    private static Duration resetDurationIfRemainingZero(ClientHttpResponse response,
                                                         String remainingHeader, String resetHeader) {
        Long remaining = parseLongOrNull(headerOrNull(response, remainingHeader));
        if (remaining == null || remaining != 0) {
            return null;
        }
        return parseHeaderDuration(headerOrNull(response, resetHeader));
    }

    private static Duration parseHeaderDuration(String raw) {
        if (raw == null || raw.isBlank() || "null".equals(raw.trim())) {
            return null;
        }
        Matcher matcher = HEADER_DURATION_PATTERN.matcher(raw.trim());
        if (!matcher.matches()
            || (matcher.group(1) == null && matcher.group(2) == null && matcher.group(3) == null)) {
            return null;
        }
        try {
            long hours = matcher.group(1) == null ? 0 : Long.parseLong(matcher.group(1));
            long minutes = matcher.group(2) == null ? 0 : Long.parseLong(matcher.group(2));
            double seconds = matcher.group(3) == null ? 0 : Double.parseDouble(matcher.group(3));
            return Duration.ofMillis(hours * 3_600_000 + minutes * 60_000 + Math.round(seconds * 1000));
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private static Long parseLongOrNull(String raw) {
        if (raw == null || raw.isBlank() || "null".equals(raw.trim())) {
            return null;
        }
        try {
            return Long.parseLong(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private String buildProviderErrorDiagnostic(int statusCode, ClientHttpResponse response) {
        String body = readErrorBody(response);
        String diagnostic;
        if (body.isBlank()) {
            diagnostic = "providerStatus=" + statusCode + " providerErrorBody=<empty>";
        } else {
            diagnostic = extractProviderErrorDetails(statusCode, body);
        }
        return redactApiKey(diagnostic.replaceAll("[\\r\\n]+", " "));
    }

    private String extractProviderErrorDetails(int statusCode, String body) {
        String prefix = "providerStatus=" + statusCode;
        try {
            JsonNode root = objectMapper.readTree(body);
            JsonNode error = root.path("error");
            String message = null;
            String code = null;
            String type = null;
            if (error.isTextual()) {
                message = textOrNull(error);
            } else if (error.isObject()) {
                message = textOrNull(error.path("message"));
                code = textOrNull(error.path("code"));
                type = textOrNull(error.path("type"));
            }
            if (message == null) {
                message = textOrNull(root.path("message"));
            }
            if (code == null) {
                code = textOrNull(root.path("code"));
            }
            if (type == null) {
                type = textOrNull(root.path("type"));
            }
            StringBuilder diagnostic = new StringBuilder(prefix);
            if (code != null) {
                diagnostic.append(" providerErrorCode=").append(code);
            }
            if (type != null) {
                diagnostic.append(" providerErrorType=").append(type);
            }
            if (message != null) {
                diagnostic.append(" providerErrorMessage=").append(message);
            }
            if (code == null && type == null && message == null) {
                diagnostic.append(" providerErrorBody=").append(body.trim());
            }
            return diagnostic.toString();
        } catch (Exception ex) {
            return prefix + " providerErrorBody=" + body.trim();
        }
    }

    private String readErrorBody(ClientHttpResponse response) {
        try {
            InputStream body = response.getBody();
            if (body == null) {
                return "";
            }
            byte[] bytes = body.readNBytes(MAX_ERROR_BODY_BYTES);
            if (bytes == null || bytes.length == 0) {
                return "";
            }
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception ex) {
            return "";
        }
    }

    private String textOrNull(JsonNode node) {
        if (node == null || node.isMissingNode() || node.isNull()) {
            return null;
        }
        String text = node.asText(null);
        return text == null || text.isBlank() ? null : text;
    }

    private String redactApiKey(String diagnostic) {
        String apiKey = properties.getApiKey();
        if (apiKey == null || apiKey.isEmpty()) {
            return diagnostic;
        }
        return diagnostic.replace(apiKey, "[redacted]");
    }
}
