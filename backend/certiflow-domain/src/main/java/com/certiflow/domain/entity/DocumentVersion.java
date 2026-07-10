package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.DocumentStatus;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class DocumentVersion {

    private String id;
    private String documentId;
    private String tenantId;
    private int version;
    private String s3Key;
    private String originalFilename;
    private String sanitizedFilename;
    private String contentType;
    private long fileSizeBytes;
    private String sha256Hash;
    private String uploadedBy;
    private Instant uploadedAt;
    private String reviewTaskId;
    private DocumentStatus status;

    public DocumentVersion() {
        this.id = UUID.randomUUID().toString();
        this.version = 1;
        this.status = DocumentStatus.UPLOADED;
    }

    public DocumentVersion(String documentId, String tenantId, int version, String s3Key,
                           String originalFilename, String sanitizedFilename, String contentType,
                           long fileSizeBytes, String sha256Hash, String uploadedBy) {
        this.id = UUID.randomUUID().toString();
        this.documentId = documentId;
        this.tenantId = tenantId;
        this.version = version;
        this.s3Key = s3Key;
        this.originalFilename = originalFilename;
        this.sanitizedFilename = sanitizedFilename;
        this.contentType = contentType;
        this.fileSizeBytes = fileSizeBytes;
        this.sha256Hash = sha256Hash;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = Instant.now();
        this.status = DocumentStatus.UPLOADED;
    }

    public DocumentVersion(String id, String documentId, String tenantId, int version, String s3Key,
                           String originalFilename, String sanitizedFilename, String contentType,
                           long fileSizeBytes, String sha256Hash, String uploadedBy, Instant uploadedAt,
                           String reviewTaskId, DocumentStatus status) {
        this.id = id;
        this.documentId = documentId;
        this.tenantId = tenantId;
        this.version = version;
        this.s3Key = s3Key;
        this.originalFilename = originalFilename;
        this.sanitizedFilename = sanitizedFilename;
        this.contentType = contentType;
        this.fileSizeBytes = fileSizeBytes;
        this.sha256Hash = sha256Hash;
        this.uploadedBy = uploadedBy;
        this.uploadedAt = uploadedAt;
        this.reviewTaskId = reviewTaskId;
        this.status = status;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getDocumentId() { return documentId; }
    public void setDocumentId(String documentId) { this.documentId = documentId; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public String getS3Key() { return s3Key; }
    public void setS3Key(String s3Key) { this.s3Key = s3Key; }
    public String getOriginalFilename() { return originalFilename; }
    public void setOriginalFilename(String originalFilename) { this.originalFilename = originalFilename; }
    public String getSanitizedFilename() { return sanitizedFilename; }
    public void setSanitizedFilename(String sanitizedFilename) { this.sanitizedFilename = sanitizedFilename; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public long getFileSizeBytes() { return fileSizeBytes; }
    public void setFileSizeBytes(long fileSizeBytes) { this.fileSizeBytes = fileSizeBytes; }
    public String getSha256Hash() { return sha256Hash; }
    public void setSha256Hash(String sha256Hash) { this.sha256Hash = sha256Hash; }
    public String getUploadedBy() { return uploadedBy; }
    public void setUploadedBy(String uploadedBy) { this.uploadedBy = uploadedBy; }
    public Instant getUploadedAt() { return uploadedAt; }
    public void setUploadedAt(Instant uploadedAt) { this.uploadedAt = uploadedAt; }
    public String getReviewTaskId() { return reviewTaskId; }
    public void setReviewTaskId(String reviewTaskId) { this.reviewTaskId = reviewTaskId; }
    public DocumentStatus getStatus() { return status; }
    public void setStatus(DocumentStatus status) { this.status = status; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DocumentVersion that = (DocumentVersion) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "DocumentVersion{id='" + id + "', documentId='" + documentId + "', version=" + version + "}";
    }
}
