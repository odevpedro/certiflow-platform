package com.certiflow.shared.exception;

import java.util.Map;

public class NotFoundException extends BusinessException {

    private static final String DEFAULT_CODE = "NOT_FOUND";
    private static final int HTTP_STATUS = 404;

    public NotFoundException(String message) {
        super(DEFAULT_CODE, message, HTTP_STATUS);
    }

    public NotFoundException(String message, Map<String, Object> details) {
        super(DEFAULT_CODE, message, HTTP_STATUS, details);
    }

    public NotFoundException(String entityType, String entityId) {
        super(DEFAULT_CODE, entityType + " not found with id: " + entityId, HTTP_STATUS,
              Map.of("entityType", entityType, "entityId", entityId));
    }

    public NotFoundException(String message, Throwable cause) {
        super(DEFAULT_CODE, message, HTTP_STATUS, cause);
    }
}
