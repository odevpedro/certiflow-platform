package com.certiflow.domain.event;

import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public record DomainEventEnvelope(
    String eventId,
    String eventType,
    int eventVersion,
    String tenantId,
    String aggregateType,
    String aggregateId,
    String correlationId,
    String causationId,
    String actorId,
    Instant occurredAt,
    Map<String, Object> payload
) implements DomainEvent {

    public DomainEventEnvelope {
        if (payload == null) {
            payload = new HashMap<>();
        }
    }

    public static DomainEventEnvelope from(DomainEvent event, Map<String, Object> payload) {
        return new DomainEventEnvelope(
            event.eventId(),
            event.eventType(),
            event.eventVersion(),
            event.tenantId(),
            event.aggregateType(),
            event.aggregateId(),
            event.correlationId(),
            event.causationId(),
            event.actorId(),
            event.occurredAt(),
            payload
        );
    }

    public static DomainEventEnvelope create(String eventType, int eventVersion, String tenantId,
                                              String aggregateType, String aggregateId,
                                              String actorId, Map<String, Object> payload) {
        return new DomainEventEnvelope(
            UUID.randomUUID().toString(),
            eventType,
            eventVersion,
            tenantId,
            aggregateType,
            aggregateId,
            null,
            null,
            actorId,
            Instant.now(),
            payload
        );
    }

    public String toJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"eventId\":\"").append(escapeJson(eventId)).append("\",");
        sb.append("\"eventType\":\"").append(escapeJson(eventType)).append("\",");
        sb.append("\"eventVersion\":").append(eventVersion).append(",");
        sb.append("\"tenantId\":\"").append(escapeJson(tenantId)).append("\",");
        sb.append("\"aggregateType\":\"").append(escapeJson(aggregateType)).append("\",");
        sb.append("\"aggregateId\":\"").append(escapeJson(aggregateId)).append("\",");
        sb.append("\"correlationId\":\"").append(escapeJson(correlationId)).append("\",");
        sb.append("\"causationId\":\"").append(escapeJson(causationId)).append("\",");
        sb.append("\"actorId\":\"").append(escapeJson(actorId)).append("\",");
        sb.append("\"occurredAt\":\"").append(occurredAt.toString()).append("\",");
        sb.append("\"payload\":").append(payloadToJson());
        sb.append("}");
        return sb.toString();
    }

    private String escapeJson(String value) {
        if (value == null) return "";
        return value.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", "\\n")
                    .replace("\r", "\\r")
                    .replace("\t", "\\t");
    }

    private String payloadToJson() {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            if (!first) sb.append(",");
            first = false;
            sb.append("\"").append(escapeJson(entry.getKey())).append("\":");
            Object value = entry.getValue();
            if (value instanceof String s) {
                sb.append("\"").append(escapeJson(s)).append("\"");
            } else if (value instanceof Number || value instanceof Boolean) {
                sb.append(value);
            } else {
                sb.append("\"").append(escapeJson(String.valueOf(value))).append("\"");
            }
        }
        sb.append("}");
        return sb.toString();
    }
}
