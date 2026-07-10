package com.certiflow.domain.enumeration;

public enum SupplierStatus {
    INVITED,
    ONBOARDING,
    UNDER_REVIEW,
    APPROVED,
    WARNING,
    NON_COMPLIANT,
    BLOCKED,
    SUSPENDED,
    REJECTED;

    public boolean canTransitionTo(SupplierStatus target) {
        return switch (this) {
            case INVITED -> target == ONBOARDING || target == REJECTED;
            case ONBOARDING -> target == UNDER_REVIEW || target == APPROVED || target == REJECTED;
            case UNDER_REVIEW -> target == APPROVED || target == WARNING || target == NON_COMPLIANT;
            case APPROVED -> target == UNDER_REVIEW || target == WARNING || target == SUSPENDED || target == BLOCKED;
            case WARNING -> target == APPROVED || target == NON_COMPLIANT || target == BLOCKED;
            case NON_COMPLIANT -> target == WARNING || target == BLOCKED || target == APPROVED;
            case BLOCKED -> target == SUSPENDED || target == APPROVED;
            case SUSPENDED -> target == APPROVED || target == BLOCKED;
            case REJECTED -> false;
        };
    }
}
