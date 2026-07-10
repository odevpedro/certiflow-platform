package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.NotificationType;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

public class Notification {

    public enum Status {
        PENDING, PROCESSING, DELIVERED, FAILED, CANCELLED
    }

    private String id;
    private String tenantId;
    private String recipient;
    private NotificationType notificationType;
    private String templateName;
    private Map<String, String> variables;
    private Status status;
    private int attempts;
    private int maxAttempts;
    private String lastError;
    private String deduplicationKey;
    private Instant scheduledAt;
    private Instant sentAt;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public Notification() {
        this.id = UUID.randomUUID().toString();
        this.status = Status.PENDING;
        this.attempts = 0;
        this.maxAttempts = 3;
        this.variables = new HashMap<>();
        this.version = 0;
    }

    public Notification(String tenantId, String recipient, NotificationType notificationType,
                        String templateName, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.recipient = recipient;
        this.notificationType = notificationType;
        this.templateName = templateName;
        this.variables = new HashMap<>();
        this.status = Status.PENDING;
        this.attempts = 0;
        this.maxAttempts = 3;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public Notification(String id, String tenantId, String recipient, NotificationType notificationType,
                        String templateName, Map<String, String> variables, Status status, int attempts,
                        int maxAttempts, String lastError, String deduplicationKey, Instant scheduledAt,
                        Instant sentAt, Instant createdAt, String createdBy, Instant updatedAt,
                        String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.recipient = recipient;
        this.notificationType = notificationType;
        this.templateName = templateName;
        this.variables = variables;
        this.status = status;
        this.attempts = attempts;
        this.maxAttempts = maxAttempts;
        this.lastError = lastError;
        this.deduplicationKey = deduplicationKey;
        this.scheduledAt = scheduledAt;
        this.sentAt = sentAt;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
        this.version = version;
    }

    public void incrementAttempts() {
        this.attempts++;
    }

    public boolean hasExceededMaxAttempts() {
        return this.attempts >= this.maxAttempts;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getRecipient() { return recipient; }
    public void setRecipient(String recipient) { this.recipient = recipient; }
    public NotificationType getNotificationType() { return notificationType; }
    public void setNotificationType(NotificationType notificationType) { this.notificationType = notificationType; }
    public String getTemplateName() { return templateName; }
    public void setTemplateName(String templateName) { this.templateName = templateName; }
    public Map<String, String> getVariables() { return variables; }
    public void setVariables(Map<String, String> variables) { this.variables = variables; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public int getAttempts() { return attempts; }
    public void setAttempts(int attempts) { this.attempts = attempts; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public String getDeduplicationKey() { return deduplicationKey; }
    public void setDeduplicationKey(String deduplicationKey) { this.deduplicationKey = deduplicationKey; }
    public Instant getScheduledAt() { return scheduledAt; }
    public void setScheduledAt(Instant scheduledAt) { this.scheduledAt = scheduledAt; }
    public Instant getSentAt() { return sentAt; }
    public void setSentAt(Instant sentAt) { this.sentAt = sentAt; }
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
        Notification that = (Notification) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Notification{id='" + id + "', type=" + notificationType + ", status=" + status + "}";
    }
}
