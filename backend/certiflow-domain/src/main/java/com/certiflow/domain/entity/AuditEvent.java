package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class AuditEvent {

    private String id;
    private String tenantId;
    private String eventType;
    private String aggregateType;
    private String aggregateId;
    private String actorId;
    private String actorEmail;
    private String action;
    private String details;
    private String correlationId;
    private String causationId;
    private String ipAddress;
    private String userAgent;
    private Instant occurredAt;

    public AuditEvent() {
        this.id = UUID.randomUUID().toString();
        this.occurredAt = Instant.now();
    }

    public AuditEvent(String tenantId, String eventType, String aggregateType, String aggregateId,
                      String actorId, String actorEmail, String action, String details) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.eventType = eventType;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.actorId = actorId;
        this.actorEmail = actorEmail;
        this.action = action;
        this.details = details;
        this.occurredAt = Instant.now();
    }

    public AuditEvent(String id, String tenantId, String eventType, String aggregateType, String aggregateId,
                      String actorId, String actorEmail, String action, String details, String correlationId,
                      String causationId, String ipAddress, String userAgent, Instant occurredAt) {
        this.id = id;
        this.tenantId = tenantId;
        this.eventType = eventType;
        this.aggregateType = aggregateType;
        this.aggregateId = aggregateId;
        this.actorId = actorId;
        this.actorEmail = actorEmail;
        this.action = action;
        this.details = details;
        this.correlationId = correlationId;
        this.causationId = causationId;
        this.ipAddress = ipAddress;
        this.userAgent = userAgent;
        this.occurredAt = occurredAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getEventType() { return eventType; }
    public void setEventType(String eventType) { this.eventType = eventType; }
    public String getAggregateType() { return aggregateType; }
    public void setAggregateType(String aggregateType) { this.aggregateType = aggregateType; }
    public String getAggregateId() { return aggregateId; }
    public void setAggregateId(String aggregateId) { this.aggregateId = aggregateId; }
    public String getActorId() { return actorId; }
    public void setActorId(String actorId) { this.actorId = actorId; }
    public String getActorEmail() { return actorEmail; }
    public void setActorEmail(String actorEmail) { this.actorEmail = actorEmail; }
    public String getAction() { return action; }
    public void setAction(String action) { this.action = action; }
    public String getDetails() { return details; }
    public void setDetails(String details) { this.details = details; }
    public String getCorrelationId() { return correlationId; }
    public void setCorrelationId(String correlationId) { this.correlationId = correlationId; }
    public String getCausationId() { return causationId; }
    public void setCausationId(String causationId) { this.causationId = causationId; }
    public String getIpAddress() { return ipAddress; }
    public void setIpAddress(String ipAddress) { this.ipAddress = ipAddress; }
    public String getUserAgent() { return userAgent; }
    public void setUserAgent(String userAgent) { this.userAgent = userAgent; }
    public Instant getOccurredAt() { return occurredAt; }
    public void setOccurredAt(Instant occurredAt) { this.occurredAt = occurredAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        AuditEvent that = (AuditEvent) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "AuditEvent{id='" + id + "', eventType='" + eventType + "', action='" + action + "'}";
    }
}
