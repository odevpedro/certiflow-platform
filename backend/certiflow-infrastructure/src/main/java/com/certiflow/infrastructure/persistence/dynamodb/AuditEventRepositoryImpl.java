package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.AuditEvent;
import com.certiflow.domain.repository.AuditEventRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
public class AuditEventRepositoryImpl extends DynamoDbRepository implements AuditEventRepository {

    @Inject
    public AuditEventRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public AuditEvent save(AuditEvent event) {
        String dateKey = DynamoDbKeyProvider.auditPkByDate(event.getTenantId(), event.getOccurredAt());
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(dateKey));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.auditSk(event.getId())));
        item.put("entityType", AttributeValue.fromS("AUDIT_EVENT"));
        item.put("id", AttributeValue.fromS(event.getId()));
        item.put("tenantId", AttributeValue.fromS(event.getTenantId()));
        item.put("eventType", AttributeValue.fromS(event.getEventType()));
        item.put("action", AttributeValue.fromS(event.getAction()));
        item.put("actorId", AttributeValue.fromS(event.getActorId()));
        item.put("actorEmail", AttributeValue.fromS(event.getActorEmail()));
        item.put("targetId", AttributeValue.fromS(event.getTargetId() != null ? event.getTargetId() : ""));
        item.put("targetType", AttributeValue.fromS(event.getTargetType() != null ? event.getTargetType() : ""));
        item.put("ipAddress", AttributeValue.fromS(event.getIpAddress() != null ? event.getIpAddress() : ""));
        item.put("userAgent", AttributeValue.fromS(event.getUserAgent() != null ? event.getUserAgent() : ""));
        item.put("occurredAt", AttributeValue.fromS(event.getOccurredAt().toString()));
        item.put("createdAt", AttributeValue.fromS(event.getCreatedAt() != null ? event.getCreatedAt().toString() : ""));

        if (event.getDetails() != null && !event.getDetails().isEmpty()) {
            Map<String, AttributeValue> detailsMap = new HashMap<>();
            for (Map.Entry<String, Object> entry : event.getDetails().entrySet()) {
                Object val = entry.getValue();
                if (val instanceof String s) {
                    detailsMap.put(entry.getKey(), AttributeValue.fromS(s));
                } else if (val instanceof Number n) {
                    detailsMap.put(entry.getKey(), AttributeValue.fromN(n.toString()));
                } else if (val instanceof Boolean b) {
                    detailsMap.put(entry.getKey(), AttributeValue.fromBool(b));
                }
            }
            item.put("details", AttributeValue.fromM(detailsMap));
        }

        item.put(GSI8_PK, AttributeValue.fromS(event.getTenantId()));
        item.put(GSI8_SK, AttributeValue.fromS(event.getOccurredAt().toString()));

        putItem(item);
        return event;
    }

    @Override
    public Optional<AuditEvent> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("AUDIT_EVENT")))
            .stream().findFirst().map(this::mapToEvent);
    }

    @Override
    public List<AuditEvent> findByTenantId(String tenantId) {
        return scanWithFilter("tenantId = :tid AND entityType = :et",
            Map.of(),
            Map.of(":tid", AttributeValue.fromS(tenantId), ":et", AttributeValue.fromS("AUDIT_EVENT")))
            .stream().map(this::mapToEvent).collect(Collectors.toList());
    }

    @Override
    public List<AuditEvent> findByTenantIdAndDateRange(String tenantId, Instant from, Instant to) {
        List<Map<String, AttributeValue>> items = query(GSI8_PK, tenantId, GSI8_NAME);
        return items.stream()
            .map(this::mapToEvent)
            .filter(e -> {
                Instant occ = e.getOccurredAt();
                return occ != null && !occ.isBefore(from) && !occ.isAfter(to);
            })
            .collect(Collectors.toList());
    }

    @Override
    public List<AuditEvent> findByTenantIdAndActorId(String tenantId, String actorId) {
        return findByTenantId(tenantId).stream()
            .filter(e -> actorId.equals(e.getActorId()))
            .collect(Collectors.toList());
    }

    @Override
    public List<AuditEvent> findByTenantIdAndTargetType(String tenantId, String targetType) {
        return findByTenantId(tenantId).stream()
            .filter(e -> targetType.equals(e.getTargetType()))
            .collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        AuditEvent event = findById(id).orElse(null);
        if (event != null) {
            String dateKey = DynamoDbKeyProvider.auditPkByDate(event.getTenantId(), event.getOccurredAt());
            Map<String, AttributeValue> key = buildKey(dateKey, DynamoDbKeyProvider.auditSk(id));
            deleteItem(key);
        }
    }

    private AuditEvent mapToEvent(Map<String, AttributeValue> item) {
        AuditEvent event = new AuditEvent();
        event.setId(getString(item, "id"));
        event.setTenantId(getString(item, "tenantId"));
        event.setEventType(getString(item, "eventType"));
        event.setAction(getString(item, "action"));
        event.setActorId(getString(item, "actorId"));
        event.setActorEmail(getString(item, "actorEmail"));
        event.setTargetId(getString(item, "targetId", null));
        event.setTargetType(getString(item, "targetType", null));
        event.setIpAddress(getString(item, "ipAddress", null));
        event.setUserAgent(getString(item, "userAgent", null));
        event.setOccurredAt(getInstant(item, "occurredAt"));
        event.setCreatedAt(getInstant(item, "createdAt"));

        AttributeValue detailsAV = item.get("details");
        if (detailsAV != null && detailsAV.hasM()) {
            Map<String, Object> details = new HashMap<>();
            for (Map.Entry<String, AttributeValue> e : detailsAV.m().entrySet()) {
                if (e.getValue().s() != null) details.put(e.getKey(), e.getValue().s());
                else if (e.getValue().n() != null) details.put(e.getKey(), e.getValue().n());
                else if (e.getValue().bool() != null) details.put(e.getKey(), e.getValue().bool());
            }
            event.setDetails(details);
        }
        return event;
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.s() != null ? v.s() : null;
    }

    private String getString(Map<String, AttributeValue> item, String key, String defaultValue) {
        String v = getString(item, key);
        return v != null && !v.isBlank() ? v : defaultValue;
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
