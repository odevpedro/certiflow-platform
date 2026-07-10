package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.DocumentStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class SupplierDocument {

    private String id;
    private String tenantId;
    private String supplierId;
    private String requirementId;
    private String requirementName;
    private DocumentStatus status;
    private int currentVersion;
    private Instant expiresAt;
    private int processingAttempts;
    private String lastProcessingError;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public SupplierDocument() {
        this.id = UUID.randomUUID().toString();
        this.status = DocumentStatus.AWAITING_UPLOAD;
        this.currentVersion = 0;
        this.processingAttempts = 0;
        this.version = 0;
    }

    public SupplierDocument(String tenantId, String supplierId, String requirementId, String requirementName,
                            String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.supplierId = supplierId;
        this.requirementId = requirementId;
        this.requirementName = requirementName;
        this.status = DocumentStatus.AWAITING_UPLOAD;
        this.currentVersion = 0;
        this.processingAttempts = 0;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public SupplierDocument(String id, String tenantId, String supplierId, String requirementId,
                            String requirementName, DocumentStatus status, int currentVersion,
                            Instant expiresAt, int processingAttempts, String lastProcessingError,
                            Instant createdAt, String createdBy, Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.supplierId = supplierId;
        this.requirementId = requirementId;
        this.requirementName = requirementName;
        this.status = status;
        this.currentVersion = currentVersion;
        this.expiresAt = expiresAt;
        this.processingAttempts = processingAttempts;
        this.lastProcessingError = lastProcessingError;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
        this.version = version;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getSupplierId() { return supplierId; }
    public void setSupplierId(String supplierId) { this.supplierId = supplierId; }
    public String getRequirementId() { return requirementId; }
    public void setRequirementId(String requirementId) { this.requirementId = requirementId; }
    public String getRequirementName() { return requirementName; }
    public void setRequirementName(String requirementName) { this.requirementName = requirementName; }
    public DocumentStatus getStatus() { return status; }
    public void setStatus(DocumentStatus status) { this.status = status; }
    public int getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(int currentVersion) { this.currentVersion = currentVersion; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public int getProcessingAttempts() { return processingAttempts; }
    public void setProcessingAttempts(int processingAttempts) { this.processingAttempts = processingAttempts; }
    public String getLastProcessingError() { return lastProcessingError; }
    public void setLastProcessingError(String lastProcessingError) { this.lastProcessingError = lastProcessingError; }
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
        SupplierDocument that = (SupplierDocument) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "SupplierDocument{id='" + id + "', requirementName='" + requirementName + "', status=" + status + "}";
    }
}
