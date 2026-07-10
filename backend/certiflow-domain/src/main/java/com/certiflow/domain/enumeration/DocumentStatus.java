package com.certiflow.domain.enumeration;

public enum DocumentStatus {
    AWAITING_UPLOAD,
    UPLOADED,
    PROCESSING,
    PENDING_REVIEW,
    APPROVED,
    REJECTED,
    EXPIRING,
    EXPIRED,
    REPLACED,
    PROCESSING_FAILED;

    public boolean canTransitionTo(DocumentStatus target) {
        return switch (this) {
            case AWAITING_UPLOAD -> target == UPLOADED || target == EXPIRED || target == REPLACED;
            case UPLOADED -> target == PROCESSING || target == PROCESSING_FAILED || target == PENDING_REVIEW;
            case PROCESSING -> target == PENDING_REVIEW || target == PROCESSING_FAILED || target == UPLOADED;
            case PENDING_REVIEW -> target == APPROVED || target == REJECTED || target == EXPIRING || target == EXPIRED;
            case APPROVED -> target == EXPIRING || target == EXPIRED || target == REPLACED || target == AWAITING_UPLOAD;
            case REJECTED -> target == AWAITING_UPLOAD || target == REPLACED;
            case EXPIRING -> target == EXPIRED || target == APPROVED || target == REPLACED;
            case EXPIRED -> target == REPLACED || target == AWAITING_UPLOAD;
            case REPLACED -> false;
            case PROCESSING_FAILED -> target == AWAITING_UPLOAD || target == UPLOADED || target == PROCESSING;
        };
    }
}
