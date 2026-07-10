package com.certiflow.shared.exception;

import java.util.Collections;
import java.util.Map;

public class BusinessException extends RuntimeException {

    private final String code;
    private final int status;
    private final Map<String, Object> details;

    public BusinessException(String code, String message, int status) {
        super(message);
        this.code = code;
        this.status = status;
        this.details = Collections.emptyMap();
    }

    public BusinessException(String code, String message, int status, Map<String, Object> details) {
        super(message);
        this.code = code;
        this.status = status;
        this.details = details != null ? Collections.unmodifiableMap(details) : Collections.emptyMap();
    }

    public BusinessException(String code, String message, int status, Throwable cause) {
        super(message, cause);
        this.code = code;
        this.status = status;
        this.details = Collections.emptyMap();
    }

    public String getCode() {
        return code;
    }

    public int getStatus() {
        return status;
    }

    public Map<String, Object> getDetails() {
        return details;
    }
}
