package com.certiflow.shared.exception;

import java.util.Map;

public class ConflictException extends BusinessException {

    /** API error identifier for this failure. */
    private static final String DEFAULT_CODE = "CONFLICT";
    /** HTTP response status for this error. */
    private static final int HTTP_STATUS = 409;

    /** Create a failure with a message for the caller. */
    public ConflictException(final String message) {
        super(DEFAULT_CODE, message, HTTP_STATUS);
    }

    /** Attach structured metadata to this failure. */
    public ConflictException(
            final String message,
            final Map<String, Object> details) {
        super(DEFAULT_CODE, message, HTTP_STATUS, details);
    }

    /** Preserve the underlying cause of this failure. */
    public ConflictException(final String message, final Throwable cause) {
        super(DEFAULT_CODE, message, HTTP_STATUS, cause);
    }

    /** Identify the field that violates a uniqueness constraint. */
    public static ConflictException duplicateResource(
            final String resourceType,
            final String field,
            final String value) {
        return new ConflictException(
            resourceType + " with " + field
                + " '" + value + "' already exists",
            Map.of("resourceType", resourceType,
                "field", field, "value", value));
    }
}
