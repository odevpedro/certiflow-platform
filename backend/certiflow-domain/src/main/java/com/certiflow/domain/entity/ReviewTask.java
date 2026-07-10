package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.ReviewTaskStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class ReviewTask {

    private String id;
    private String tenantId;
    private String documentId;
    private String supplierId;
    private String assignedTo;
    private String assignedBy;
    private ReviewTaskStatus status;
    private ReviewDecision decision;
    private String notes;
    private Instant assignedAt;
    private Instant completedAt;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public ReviewTask() {
        this.id = UUID.randomUUID().toString();
        this.status = ReviewTaskStatus.OPEN;
        this.version = 0;
    }

    public ReviewTask(String tenantId, String documentId, String supplierId, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.documentId = documentId;
        this.supplierId = supplierId;
        this.status = ReviewTaskStatus.OPEN;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public ReviewTask(String id, String tenantId, String documentId, String supplierId, String assignedTo,
                      String assignedBy, ReviewTaskStatus status, ReviewDecision decision, String notes,
                      Instant assignedAt, Instant completedAt, Instant createdAt, String createdBy,
                      Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.documentId = documentId;
        this.supplierId = supplierId;
        this.assignedTo = assignedTo;
        this.assignedBy = assignedBy;
        this.status = status;
        this.decision = decision;
        this.notes = notes;
        this.assignedAt = assignedAt;
        this.completedAt = completedAt;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
        this.version = version;
    }

    public void changeStatus(ReviewTaskStatus newStatus) {
        if (!status.canTransitionTo(newStatus)) {
            throw new IllegalStateException("Cannot transition from " + status + " to " + newStatus);
        }
        this.status = newStatus;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }
    public String getSupplierId() { return supplierId; }
    public void setSupplierId(String supplierId) { this.supplierId = supplierId; }
    public String getAssignedTo() { return assignedTo; }
    public void setAssignedTo(String assignedTo) { this.assignedTo = assignedTo; }
    public String getAssignedBy() { return assignedBy; }
    public void setAssignedBy(String assignedBy) { this.assignedBy = assignedBy; }
    public ReviewTaskStatus getStatus() { return status; }
    public void setStatus(ReviewTaskStatus status) { this.status = status; }
    public ReviewDecision getDecision() { return decision; }
    public void setDecision(ReviewDecision decision) { this.decision = decision; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getAssignedAt() { return assignedAt; }
    public void setAssignedAt(Instant assignedAt) { this.assignedAt = assignedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ReviewTask that = (ReviewTask) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ReviewTask{id='" + id + "', status=" + status + "}";
    }
}
