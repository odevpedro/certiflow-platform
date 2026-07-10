package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Subscription {

    public enum Status {
        ACTIVE, EXPIRED, CANCELLED, TRIAL
    }

    private String id;
    private String tenantId;
    private String planId;
    private String planCode;
    private Status status;
    private Instant currentPeriodStart;
    private Instant currentPeriodEnd;
    private Instant trialEndsAt;
    private boolean cancelAtPeriodEnd;
    private Instant createdAt;
    private Instant updatedAt;
    private int version;

    public Subscription() {
        this.id = UUID.randomUUID().toString();
        this.status = Status.TRIAL;
        this.version = 0;
    }

    public Subscription(String tenantId, String planId, String planCode, Instant currentPeriodStart,
                        Instant currentPeriodEnd) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.planId = planId;
        this.planCode = planCode;
        this.status = Status.ACTIVE;
        this.currentPeriodStart = currentPeriodStart;
        this.currentPeriodEnd = currentPeriodEnd;
        this.version = 0;
    }

    public Subscription(String id, String tenantId, String planId, String planCode, Status status,
                        Instant currentPeriodStart, Instant currentPeriodEnd, Instant trialEndsAt,
                        boolean cancelAtPeriodEnd, Instant createdAt, Instant updatedAt, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.planId = planId;
        this.planCode = planCode;
        this.status = status;
        this.currentPeriodStart = currentPeriodStart;
        this.currentPeriodEnd = currentPeriodEnd;
        this.trialEndsAt = trialEndsAt;
        this.cancelAtPeriodEnd = cancelAtPeriodEnd;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getPlanId() { return planId; }
    public void setPlanId(String planId) { this.planId = planId; }
    public String getPlanCode() { return planCode; }
    public void setPlanCode(String planCode) { this.planCode = planCode; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getCurrentPeriodStart() { return currentPeriodStart; }
    public void setCurrentPeriodStart(Instant currentPeriodStart) { this.currentPeriodStart = currentPeriodStart; }
    public Instant getCurrentPeriodEnd() { return currentPeriodEnd; }
    public void setCurrentPeriodEnd(Instant currentPeriodEnd) { this.currentPeriodEnd = currentPeriodEnd; }
    public Instant getTrialEndsAt() { return trialEndsAt; }
    public void setTrialEndsAt(Instant trialEndsAt) { this.trialEndsAt = trialEndsAt; }
    public boolean isCancelAtPeriodEnd() { return cancelAtPeriodEnd; }
    public void setCancelAtPeriodEnd(boolean cancelAtPeriodEnd) { this.cancelAtPeriodEnd = cancelAtPeriodEnd; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    public boolean isActive() {
        return status == Status.ACTIVE || status == Status.TRIAL;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Subscription that = (Subscription) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Subscription{id='" + id + "', tenantId='" + tenantId + "', planCode='" + planCode + "', status=" + status + "}";
    }
}
