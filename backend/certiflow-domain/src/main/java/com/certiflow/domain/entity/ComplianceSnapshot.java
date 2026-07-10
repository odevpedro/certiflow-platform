package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.ComplianceStatus;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class ComplianceSnapshot {

    private String id;
    private String tenantId;
    private String supplierId;
    private ComplianceStatus status;
    private double score;
    private int totalRequirements;
    private int fulfilledRequirements;
    private int pendingRequirements;
    private int expiredRequirements;
    private int nonCompliantRequirements;
    private Map<String, Object> details;
    private Instant calculatedAt;
    private Instant createdAt;

    public ComplianceSnapshot() {
        this.id = UUID.randomUUID().toString();
        this.status = ComplianceStatus.NOT_EVALUATED;
        this.details = new HashMap<>();
    }

    public ComplianceSnapshot(String tenantId, String supplierId) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.supplierId = supplierId;
        this.status = ComplianceStatus.NOT_EVALUATED;
        this.details = new HashMap<>();
        this.calculatedAt = Instant.now();
    }

    public ComplianceSnapshot(String id, String tenantId, String supplierId, ComplianceStatus status, double score,
                              int totalRequirements, int fulfilledRequirements, int pendingRequirements,
                              int expiredRequirements, int nonCompliantRequirements, Map<String, Object> details,
                              Instant calculatedAt, Instant createdAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.supplierId = supplierId;
        this.status = status;
        this.score = score;
        this.totalRequirements = totalRequirements;
        this.fulfilledRequirements = fulfilledRequirements;
        this.pendingRequirements = pendingRequirements;
        this.expiredRequirements = expiredRequirements;
        this.nonCompliantRequirements = nonCompliantRequirements;
        this.details = details;
        this.calculatedAt = calculatedAt;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getSupplierId() { return supplierId; }
    public void setSupplierId(String supplierId) { this.supplierId = supplierId; }
    public ComplianceStatus getStatus() { return status; }
    public void setStatus(ComplianceStatus status) { this.status = status; }
    public double getScore() { return score; }
    public void setScore(double score) { this.score = score; }
    public int getTotalRequirements() { return totalRequirements; }
    public void setTotalRequirements(int totalRequirements) { this.totalRequirements = totalRequirements; }
    public int getFulfilledRequirements() { return fulfilledRequirements; }
    public void setFulfilledRequirements(int fulfilledRequirements) { this.fulfilledRequirements = fulfilledRequirements; }
    public int getPendingRequirements() { return pendingRequirements; }
    public void setPendingRequirements(int pendingRequirements) { this.pendingRequirements = pendingRequirements; }
    public int getExpiredRequirements() { return expiredRequirements; }
    public void setExpiredRequirements(int expiredRequirements) { this.expiredRequirements = expiredRequirements; }
    public int getNonCompliantRequirements() { return nonCompliantRequirements; }
    public void setNonCompliantRequirements(int nonCompliantRequirements) { this.nonCompliantRequirements = nonCompliantRequirements; }
    public Map<String, Object> getDetails() { return details; }
    public void setDetails(Map<String, Object> details) { this.details = details; }
    public Instant getCalculatedAt() { return calculatedAt; }
    public void setCalculatedAt(Instant calculatedAt) { this.calculatedAt = calculatedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ComplianceSnapshot that = (ComplianceSnapshot) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ComplianceSnapshot{id='" + id + "', status=" + status + ", score=" + score + "}";
    }
}
