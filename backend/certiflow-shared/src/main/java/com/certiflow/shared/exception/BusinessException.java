package com.certiflow.shared.exception;

import java.util.Collections;
import java.util.Map;

public class BusinessException extends RuntimeException {

    /** Stable error identifier returned to callers. */
    private final String code;
    /** HTTP status associated with the failure. */
    private final int status;
    /** Read-only view of the error metadata. */
    private final Map<String, Object> details;

    /** Create a failure with a message for the caller. */
    public BusinessException(
            final String errorCode,
            final String message,
            final int httpStatus) {
        super(message);
        this.code = errorCode;
        this.status = httpStatus;
        this.details = Collections.emptyMap();
    }

    /** Attach structured metadata to this failure. */
    public BusinessException(
            final String errorCode,
            final String message,
            final int httpStatus,
            final Map<String, Object> metadata) {
        super(message);
        this.code = errorCode;
        this.status = httpStatus;
        this.details = metadata == null
                ? Collections.emptyMap()
                : Collections.unmodifiableMap(metadata);
    }

    /** Preserve the underlying cause of this failure. */
    public BusinessException(
            final String errorCode,
            final String message,
            final int httpStatus,
            final Throwable cause) {
        super(message, cause);
        this.code = errorCode;
        this.status = httpStatus;
        this.details = Collections.emptyMap();
    }

    /** Return the API error identifier. */
    public String getCode() {
        return code;
    }

    /** Return the HTTP response status. */
    public int getStatus() {
        return status;
    }

    /** Return the read-only error metadata. */
    public Map<String, Object> getDetails() {
        return details;
    }
}
