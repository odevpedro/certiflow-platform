package com.certiflow.domain.enumeration;

public enum ReviewTaskStatus {
    OPEN,
    ASSIGNED,
    IN_REVIEW,
    APPROVED,
    REJECTED,
    CANCELLED;

    public boolean canTransitionTo(ReviewTaskStatus target) {
        if (target == CANCELLED) {
            return this != CANCELLED && this != APPROVED && this != REJECTED;
        }
        return switch (this) {
            case OPEN -> target == ASSIGNED || target == CANCELLED;
            case ASSIGNED -> target == IN_REVIEW || target == OPEN || target == CANCELLED;
            case IN_REVIEW -> target == APPROVED || target == REJECTED || target == CANCELLED;
            case APPROVED -> false;
            case REJECTED -> false;
            case CANCELLED -> false;
        };
    }
}
