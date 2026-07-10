package com.certiflow.domain.exception;

public class TenantIsolationException extends DomainException {

    private final String expectedTenantId;
    private final String actualTenantId;

    public TenantIsolationException(String expectedTenantId, String actualTenantId) {
        super("Cross-tenant access denied. Expected tenant: " + expectedTenantId
            + ", but attempted with tenant: " + actualTenantId);
        this.expectedTenantId = expectedTenantId;
        this.actualTenantId = actualTenantId;
    }

    public String getExpectedTenantId() {
        return expectedTenantId;
    }

    public String getActualTenantId() {
        return actualTenantId;
    }
}
