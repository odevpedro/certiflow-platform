package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class OutboxEvent {

    public enum Status {
        PENDING, PUBLISHED, FAILED, CANCELLED
    }

    private String id;
    private String eventType;
    private int eventVersion;
    private String tenantId;
    private String aggregateType;
    private String aggregateId;
    private String correlationId;
    private String causationId;
    private String actorId;
    private String actorEmail;
    private String payload;
    private Status status;
    private int attemptCount;
    private int maxAttempts;
    private String lastError;
    private Instant nextAttemptAt;
    private String partitionKey;
    private Instant createdAt;
    private Instant publishedAt;

    public OutboxEvent() {
        this.id = UUID.randomUUID().toString();
        this.status = Status.PENDING;
        this.attemptCount = 0;
        this.maxAttempts = 5;
    }

    public OutboxEvent(String eventType, int eventVersion, String tenantId, String aggregateType,
                       String aggregateId, String actorId, String actorEmail, String payload,
                       String partitionKey) {
        this.id = UUID.randomUUID().toString();
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.tenantId = tenantId;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.actorId = actorId;
        this.actorEmail = actorEmail;
        this.payload = payload;
        this.status = Status.PENDING;
        this.attemptCount = 0;
        this.maxAttempts = 5;
        this.partitionKey = partitionKey;
        this.createdAt = Instant.now();
    }

    public OutboxEvent(String id, String eventType, int eventVersion, String tenantId,
                       String aggregateType, String aggregateId, String correlationId, String causationId,
                       String actorId, String actorEmail, String payload, Status status, int attemptCount,
                       int maxAttempts, String lastError, Instant nextAttemptAt, String partitionKey,
                       Instant createdAt, Instant publishedAt) {
        this.id = id;
        this.eventType = eventType;
        this.eventVersion = eventVersion;
        this.tenantId = tenantId;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.correlationId = correlationId;
        this.causationId = causationId;
        this.actorId = actorId;
        this.actorEmail = actorEmail;
        this.payload = payload;
        this.status = status;
        this.attemptCount = attemptCount;
        this.maxAttempts = maxAttempts;
        this.lastError = lastError;
        this.nextAttemptAt = nextAttemptAt;
        this.partitionKey = partitionKey;
        this.createdAt = createdAt;
        this.publishedAt = publishedAt;
    }

    public void markPublished() {
        this.status = Status.PUBLISHED;
        this.publishedAt = Instant.now();
    }

    public void markFailed(String error) {
        this.attemptCount++;
        this.lastError = error;
        if (this.attemptCount >= this.maxAttempts) {
            this.status = Status.FAILED;
        }
    }

    public void incrementAttempt() {
        this.attemptCount++;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public int getEventVersion() { return eventVersion; }
    public void setEventVersion(int eventVersion) { this.eventVersion = eventVersion; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getAggregateType() { return aggregateType; }
    public void setAggregateType(String aggregateType) { this.aggregateType = aggregateType; }
    public String getAggregateId() { return aggregateId; }
    public void setAggregateId(String aggregateId) { this.aggregateId = aggregateId; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public String getCausationId() { return causationId; }
    public void setCausationId(String causationId) { this.causationId = causationId; }
    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }
    public String getActorEmail() { return actorEmail; }
    public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }
    public String getPayload() { return payload; }
    public void setPayload(String payload) { this.payload = payload; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public int getAttemptCount() { return attemptCount; }
    public void setAttemptCount(int attemptCount) { this.attemptCount = attemptCount; }
    public int getMaxAttempts() { return maxAttempts; }
    public void setMaxAttempts(int maxAttempts) { this.maxAttempts = maxAttempts; }
    public String getLastError() { return lastError; }
    public void setLastError(String lastError) { this.lastError = lastError; }
    public Instant getNextAttemptAt() { return nextAttemptAt; }
    public void setNextAttemptAt(Instant nextAttemptAt) { this.nextAttemptAt = nextAttemptAt; }
    public String getPartitionKey() { return partitionKey; }
    public void setPartitionKey(String partitionKey) { this.partitionKey = partitionKey; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getPublishedAt() { return publishedAt; }
    public void setPublishedAt(Instant publishedAt) { this.publishedAt = publishedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        OutboxEvent that = (OutboxEvent) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "OutboxEvent{id='" + id + "', eventType='" + eventType + "', status=" + status + "}";
    }
}
