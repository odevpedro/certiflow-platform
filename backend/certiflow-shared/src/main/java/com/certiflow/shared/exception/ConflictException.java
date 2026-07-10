package com.certiflow.shared.exception;

import java.util.Map;

public class ConflictException extends BusinessException {

    private static final String DEFAULT_CODE = "CONFLICT";
    private static final int HTTP_STATUS = 409;

    public ConflictException(String message) {
        super(DEFAULT_CODE, message, HTTP_STATUS);
    }

    public ConflictException(String message, Map<String, Object> details) {
        super(DEFAULT_CODE, message, HTTP_STATUS, details);
    }

    public ConflictException(String message, Throwable cause) {
        super(DEFAULT_CODE, message, HTTP_STATUS, cause);
    }

    public static ConflictException duplicateResource(String resourceType, String field, String value) {
        return new ConflictException(resourceType + " with " + field + " '" + value + "' already exists",
            Map.of("resourceType", resourceType, "field", field, "value", value));
    }
}
