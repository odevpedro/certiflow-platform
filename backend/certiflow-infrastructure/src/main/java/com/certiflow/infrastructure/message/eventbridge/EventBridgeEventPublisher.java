package com.certiflow.infrastructure.message.eventbridge;

import com.certiflow.application.port.EventPublisher;
import com.certiflow.domain.event.DomainEventEnvelope;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.eventbridge.model.PutEventsResponse;

import java.util.ArrayList;
import java.util.List;

@ApplicationScoped
public class EventBridgeEventPublisher implements EventPublisher {

    private static final Logger LOG = LoggerFactory.getLogger(EventBridgeEventPublisher.class);
    private static final String EVENT_BUS_NAME = "certiflow-events";
    private static final String EVENT_SOURCE = "com.certiflow";

    private final EventBridgeClient eventBridgeClient;
    private final ObjectMapper objectMapper;

    @Inject
    public EventBridgeEventPublisher(EventBridgeClient eventBridgeClient, ObjectMapper objectMapper) {
        this.eventBridgeClient = eventBridgeClient;
        this.objectMapper = objectMapper;
    }

    @Override
    public void publish(DomainEventEnvelope event) {
        PutEventsRequestEntry entry = toEntry(event);
        PutEventsRequest request = PutEventsRequest.builder()
            .entries(entry)
            .build();

        PutEventsResponse response = eventBridgeClient.putEvents(request);
        if (response.failedEntryCount() > 0) {
            LOG.error("Failed to publish event {} to EventBridge: {}", event.eventId(), response);
        } else {
            LOG.debug("Published event {} to EventBridge", event.eventId());
        }
    }

    @Override
    public void publishAll(List<DomainEventEnvelope> events) {
        if (events == null || events.isEmpty()) return;

        List<PutEventsRequestEntry> entries = new ArrayList<>();
        for (DomainEventEnvelope event : events) {
            entries.add(toEntry(event));
        }

        PutEventsRequest request = PutEventsRequest.builder()
            .entries(entries)
            .build();

        PutEventsResponse response = eventBridgeClient.putEvents(request);
        if (response.failedEntryCount() > 0) {
            LOG.error("Failed to publish {} out of {} events to EventBridge",
                response.failedEntryCount(), events.size());
        } else {
            LOG.debug("Published {} events to EventBridge", events.size());
        }
    }

    private PutEventsRequestEntry toEntry(DomainEventEnvelope event) {
        try {
            return PutEventsRequestEntry.builder()
                .eventBusName(EVENT_BUS_NAME)
                .source(EVENT_SOURCE)
                .detailType(event.eventType())
                .detail(objectMapper.writeValueAsString(event))
                .resources()
                .build();
        } catch (JsonProcessingException e) {
            throw new RuntimeException("Failed to serialize event envelope: " + event.eventId(), e);
        }
    }
}
