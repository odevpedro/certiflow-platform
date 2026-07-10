package com.certiflow.api.error;

import com.certiflow.shared.util.CorrelationIdUtil;

import java.time.Instant;
import java.util.Map;

public record ErrorResponse(
    String code,
    String message,
    int status,
    Map<String, Object> details,
    String timestamp,
    String correlationId
) {
    public ErrorResponse(String code, String message, int status) {
        this(code, message, status, null, Instant.now().toString(), CorrelationIdUtil.get());
    }

    public ErrorResponse(String code, String message, int status, Map<String, Object> details) {
        this(code, message, status, details, Instant.now().toString(), CorrelationIdUtil.get());
    }
}
