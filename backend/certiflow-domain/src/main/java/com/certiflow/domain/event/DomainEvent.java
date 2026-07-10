package com.certiflow.domain.event;

import java.time.Instant;

public interface DomainEvent {
    String eventId();
    String eventType();
    int eventVersion();
    String tenantId();
    String aggregateType();
    String aggregateId();
    String correlationId();
    String causationId();
    String actorId();
    Instant occurredAt();
}
