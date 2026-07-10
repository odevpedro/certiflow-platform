package com.certiflow.application.service;

import com.certiflow.application.port.EventPublisher;
import com.certiflow.domain.entity.Outbox;
import com.certiflow.domain.event.DomainEventEnvelope;
import com.certiflow.domain.repository.OutboxRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Instant;
import java.util.List;

@ApplicationScoped
public class OutboxService {

    private static final Logger LOG = LoggerFactory.getLogger(OutboxService.class);

    private final OutboxRepository outboxRepository;
    private final EventPublisher eventPublisher;
    private final ObjectMapper objectMapper;

    @Inject
    public OutboxService(OutboxRepository outboxRepository, EventPublisher eventPublisher, ObjectMapper objectMapper) {
        this.outboxRepository = outboxRepository;
        this.eventPublisher = eventPublisher;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public Outbox enqueueEvent(String tenantId, String eventType, String aggregateType,
                                String aggregateId, Object payload) {
        try {
            String payloadJson = objectMapper.writeValueAsString(payload);
            Outbox outbox = new Outbox(tenantId, eventType, aggregateType, aggregateId, payloadJson, Instant.now());
            outbox.setCreatedAt(Instant.now());
            return outboxRepository.save(outbox);
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize outbox payload", e);
        }
    }

    @Transactional
    public void processPendingEvents() {
        Instant now = Instant.now();
        List<Outbox> pendingEvents = outboxRepository.findPendingBefore(now);

        for (Outbox outbox : pendingEvents) {
            try {
                DomainEventEnvelope envelope = new DomainEventEnvelope(
                    outbox.getId(),
                    outbox.getEventType(),
                    "com.certiflow",
                    outbox.getAggregateType(),
                    outbox.getAggregateId(),
                    outbox.getTenantId(),
                    "system",
                    outbox.getPayload(),
                    outbox.getCreatedAt()
                );

                eventPublisher.publish(envelope);
                outbox.markPublished();
                outboxRepository.save(outbox);
                LOG.info("Published outbox event {} type {}", outbox.getId(), outbox.getEventType());
            } catch (Exception e) {
                LOG.error("Failed to publish outbox event {}: {}", outbox.getId(), e.getMessage(), e);
                outbox.markFailed(e.getMessage());
                outboxRepository.save(outbox);
            }
        }
    }

    public long countPending() {
        return outboxRepository.countPending();
    }
}
