package com.certiflow.domain.exception;

public class IdempotencyViolationException extends DomainException {

    private final String idempotencyKey;

    public IdempotencyViolationException(String idempotencyKey) {
        super("Idempotency violation for key: " + idempotencyKey);
        this.idempotencyKey = idempotencyKey;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }
}
