package com.certiflow.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public class AuditEventFormatter {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ISO_LOCAL_DATE
            .withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter HOUR_FORMAT = DateTimeFormatter.ofPattern("HH")
            .withZone(ZoneOffset.UTC);

    private final ObjectMapper mapper;

    public AuditEventFormatter() {
        this.mapper = new ObjectMapper()
                .registerModule(new JavaTimeModule())
                .disable(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS);
    }

    public String toJsonLine(JsonNode auditEvent) {
        try {
            return mapper.writeValueAsString(auditEvent) + "\n";
        } catch (JsonProcessingException e) {
            return "{\"error\":\"serialization_failed\",\"raw\":" + auditEvent.toString() + "}\n";
        }
    }

    public String buildS3Key(String tenantId, Instant timestamp, String eventId) {
        var date = DATE_FORMAT.format(timestamp);
        var hour = HOUR_FORMAT.format(timestamp);
        var parts = date.split("-");
        var year = parts[0];
        var month = parts[1];
        var day = parts[2];

        return String.format("audit/%s/%s/%s/%s/%s/events-%s.jsonl",
                sanitize(tenantId), year, month, day, hour, sanitize(eventId));
    }

    public JsonNode enrichEvent(JsonNode event, Instant receivedAt) {
        var enriched = ((com.fasterxml.jackson.databind.node.ObjectNode) event).deepCopy();
        enriched.put("_receivedAt", receivedAt.toString());
        enriched.put("_formatVersion", "1.0");
        return enriched;
    }

    private String sanitize(String value) {
        if (value == null) return "unknown";
        return value.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
