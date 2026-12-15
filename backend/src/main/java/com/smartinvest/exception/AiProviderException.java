package com.smartinvest.exception;

import java.time.Duration;

public class AiProviderException extends RuntimeException {

    private final String code;
    private final String providerErrorDetails;
    private final Duration retryAfter;

    public AiProviderException(String code, String message) {
        this(code, message, null, null, null);
    }

    public AiProviderException(String code, String message, Throwable cause) {
        this(code, message, null, cause, null);
    }

    public AiProviderException(String code, String message, String providerErrorDetails) {
        this(code, message, providerErrorDetails, null, null);
    }

    public AiProviderException(String code, String message, String providerErrorDetails, Throwable cause) {
        this(code, message, providerErrorDetails, cause, null);
    }

    public AiProviderException(String code, String message, String providerErrorDetails, Throwable cause, Duration retryAfter) {
        super(message, cause);
        this.code = code;
        this.providerErrorDetails = providerErrorDetails;
        this.retryAfter = retryAfter;
    }

    public String getCode() {
        return code;
    }

    public String getProviderErrorDetails() {
        return providerErrorDetails;
    }

    public Duration getRetryAfter() {
        return retryAfter;
    }
}
