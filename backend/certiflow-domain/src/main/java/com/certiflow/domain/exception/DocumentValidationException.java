package com.certiflow.domain.exception;

public class DocumentValidationException extends DomainException {

    public DocumentValidationException(String message) {
        super(message);
    }

    public DocumentValidationException(String message, Throwable cause) {
        super(message, cause);
    }
}
