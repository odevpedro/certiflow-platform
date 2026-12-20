package com.certiflow.shared.exception;

import java.util.Map;

public class ForbiddenException extends BusinessException {

    /** API error identifier for this failure. */
    private static final String DEFAULT_CODE = "FORBIDDEN";
    /** HTTP response status for this error. */
    private static final int HTTP_STATUS = 403;

    /** Create a failure with a message for the caller. */
    public ForbiddenException(final String message) {
        super(DEFAULT_CODE, message, HTTP_STATUS);
    }

    /** Attach structured metadata to this failure. */
    public ForbiddenException(
            final String message,
            final Map<String, Object> details) {
        super(DEFAULT_CODE, message, HTTP_STATUS, details);
    }

    /** Preserve the underlying cause of this failure. */
    public ForbiddenException(final String message, final Throwable cause) {
        super(DEFAULT_CODE, message, HTTP_STATUS, cause);
    }

    /** Identify the permission required for this operation. */
    public static ForbiddenException missingPermission(
            final String permission) {
        return new ForbiddenException(
            "Missing required permission: " + permission,
            Map.of("permission", permission));
    }
}
