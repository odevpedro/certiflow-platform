package com.certiflow.domain.exception;

import com.certiflow.domain.enumeration.DocumentStatus;

public class DocumentStatusTransitionException extends DomainException {

    private final DocumentStatus currentStatus;
    private final DocumentStatus targetStatus;

    public DocumentStatusTransitionException(DocumentStatus current, DocumentStatus target) {
        super("Invalid document status transition from " + current + " to " + target);
        this.currentStatus = current;
        this.targetStatus = target;
    }

    public DocumentStatus getCurrentStatus() {
        return currentStatus;
    }

    public DocumentStatus getTargetStatus() {
        return targetStatus;
    }
}
