package com.certiflow.shared.exception;

import java.util.Map;

public class NotFoundException extends BusinessException {

    /** API error identifier for this failure. */
    private static final String DEFAULT_CODE = "NOT_FOUND";
    /** HTTP response status for this error. */
    private static final int HTTP_STATUS = 404;

    /** Create a failure with a message for the caller. */
    public NotFoundException(final String message) {
        super(DEFAULT_CODE, message, HTTP_STATUS);
    }

    /** Attach structured metadata to this failure. */
    public NotFoundException(
            final String message,
            final Map<String, Object> details) {
        super(DEFAULT_CODE, message, HTTP_STATUS, details);
    }

    /** Report the entity that could not be found. */
    public NotFoundException(final String entityType, final String entityId) {
        super(DEFAULT_CODE,
              entityType + " not found with id: " + entityId, HTTP_STATUS,
              Map.of("entityType", entityType, "entityId", entityId));
    }

    /** Preserve the underlying cause of this failure. */
    public NotFoundException(final String message, final Throwable cause) {
        super(DEFAULT_CODE, message, HTTP_STATUS, cause);
    }
}
