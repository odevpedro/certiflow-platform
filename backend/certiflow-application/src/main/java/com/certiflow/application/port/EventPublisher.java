package com.certiflow.application.port;

import com.certiflow.domain.event.DomainEventEnvelope;

import java.util.List;

public interface EventPublisher {
    void publish(DomainEventEnvelope event);
    void publishAll(List<DomainEventEnvelope> events);
}
