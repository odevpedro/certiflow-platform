package com.certiflow.shared.exception;

import java.util.Map;

public class ForbiddenException extends BusinessException {

    /** API error identifier for this failure. */
    private static final String DEFAULT_CODE = "FORBIDDEN";
    /** HTTP response status for this error. */
    private static final int HTTP_STATUS = 403;

    /**
     * Create a failure with a message for the caller.
     *
     * @param message description of the failure
     */
    public ForbiddenException(final String message) {
        super(DEFAULT_CODE, message, HTTP_STATUS);
    }

    /**
     * Attach structured metadata to this failure.
     *
     * @param message description of the failure
     * @param details additional fields for the client
     */
    public ForbiddenException(
            final String message,
            final Map<String, Object> details) {
        super(DEFAULT_CODE, message, HTTP_STATUS, details);
    }

    /**
     * Preserve the underlying cause of this failure.
     *
     * @param message description of the failure
     * @param cause original exception
     */
    public ForbiddenException(final String message, final Throwable cause) {
        super(DEFAULT_CODE, message, HTTP_STATUS, cause);
    }

    /**
     * Identify the permission required for this operation.
     *
     * @param permission permission required for the action
     * @return the access error for the given permission
     */
    public static ForbiddenException missingPermission(
            final String permission) {
        return new ForbiddenException(
            "Missing required permission: " + permission,
            Map.of("permission", permission));
    }
}
