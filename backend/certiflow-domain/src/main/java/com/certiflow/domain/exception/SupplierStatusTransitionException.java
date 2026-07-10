package com.certiflow.domain.exception;

import com.certiflow.domain.enumeration.SupplierStatus;

public class SupplierStatusTransitionException extends DomainException {

    private final SupplierStatus currentStatus;
    private final SupplierStatus targetStatus;

    public SupplierStatusTransitionException(SupplierStatus current, SupplierStatus target) {
        super("Invalid status transition from " + current + " to " + target);
        this.currentStatus = current;
        this.targetStatus = target;
    }

    public SupplierStatus getCurrentStatus() {
        return currentStatus;
    }

    public SupplierStatus getTargetStatus() {
        return targetStatus;
    }
}
