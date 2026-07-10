package com.certiflow.shared.exception;

import java.util.Map;

public class ForbiddenException extends BusinessException {

    private static final String DEFAULT_CODE = "FORBIDDEN";
    private static final int HTTP_STATUS = 403;

    public ForbiddenException(String message) {
        super(DEFAULT_CODE, message, HTTP_STATUS);
    }

    public ForbiddenException(String message, Map<String, Object> details) {
        super(DEFAULT_CODE, message, HTTP_STATUS, details);
    }

    public ForbiddenException(String message, Throwable cause) {
        super(DEFAULT_CODE, message, HTTP_STATUS, cause);
    }

    public static ForbiddenException missingPermission(String permission) {
        return new ForbiddenException("Missing required permission: " + permission,
            Map.of("permission", permission));
    }
}
