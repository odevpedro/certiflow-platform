package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.Outbox;
import com.certiflow.domain.repository.OutboxRepository;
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
public class OutboxRepositoryImpl extends DynamoDbRepository implements OutboxRepository {

    @Inject
    public OutboxRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public Outbox save(Outbox outbox) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(outbox.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.outboxSk(outbox.getId())));
        item.put("entityType", AttributeValue.fromS("OUTBOX"));
        item.put("id", AttributeValue.fromS(outbox.getId()));
        item.put("tenantId", AttributeValue.fromS(outbox.getTenantId()));
        item.put("eventType", AttributeValue.fromS(outbox.getEventType()));
        item.put("aggregateType", AttributeValue.fromS(outbox.getAggregateType()));
        item.put("aggregateId", AttributeValue.fromS(outbox.getAggregateId()));
        item.put("payload", AttributeValue.fromS(outbox.getPayload()));
        item.put("status", AttributeValue.fromS(outbox.getStatus().name()));
        item.put("retryCount", AttributeValue.fromN(String.valueOf(outbox.getRetryCount())));
        item.put("maxRetries", AttributeValue.fromN(String.valueOf(outbox.getMaxRetries())));
        item.put("nextAttemptAt", AttributeValue.fromS(outbox.getNextAttemptAt() != null ? outbox.getNextAttemptAt().toString() : ""));
        item.put("lastAttemptAt", AttributeValue.fromS(outbox.getLastAttemptAt() != null ? outbox.getLastAttemptAt().toString() : ""));
        item.put("lastError", AttributeValue.fromS(outbox.getLastError() != null ? outbox.getLastError() : ""));
        item.put("createdAt", AttributeValue.fromS(outbox.getCreatedAt() != null ? outbox.getCreatedAt().toString() : ""));

        item.put(GSI9_PK, AttributeValue.fromS(outbox.getStatus().name()));
        item.put(GSI9_SK, AttributeValue.fromS(outbox.getNextAttemptAt() != null ? outbox.getNextAttemptAt().toString() : ""));

        putItem(item);
        return outbox;
    }

    @Override
    public Optional<Outbox> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("OUTBOX")))
            .stream().findFirst().map(this::mapToOutbox);
    }

    @Override
    public List<Outbox> findByStatus(Outbox.Status status) {
        return scanWithFilter("#st = :st AND entityType = :et",
            Map.of("#st", "status"),
            Map.of(":st", AttributeValue.fromS(status.name()), ":et", AttributeValue.fromS("OUTBOX")))
            .stream().map(this::mapToOutbox).collect(Collectors.toList());
    }

    @Override
    public List<Outbox> findPendingBefore(Instant before) {
        Map<String, String> ean = new HashMap<>();
        ean.put("#pk", GSI9_PK);
        ean.put("#sk", GSI9_SK);
        Map<String, AttributeValue> eav = new HashMap<>();
        eav.put(":pk", AttributeValue.fromS(Outbox.Status.PENDING.name()));
        eav.put(":sk", AttributeValue.fromS(before.toString()));

        var response = dynamoDbClient.query(
            software.amazon.awssdk.services.dynamodb.model.QueryRequest.builder()
                .tableName(TABLE_NAME)
                .indexName(GSI9_NAME)
                .keyConditionExpression("#pk = :pk AND #sk <= :sk")
                .expressionAttributeNames(ean)
                .expressionAttributeValues(eav)
                .build()
        );
        return response.items().stream().map(this::mapToOutbox).collect(Collectors.toList());
    }

    @Override
    public List<Outbox> findByTenantId(String tenantId) {
        return query(DynamoDbKeyProvider.tenantPk(tenantId)).stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                return sk.startsWith("OUTBOX#");
            })
            .map(this::mapToOutbox)
            .collect(Collectors.toList());
    }

    @Override
    public long countPending() {
        return findByStatus(Outbox.Status.PENDING).size();
    }

    @Override
    public void deleteById(String id) {
        Outbox outbox = findById(id).orElse(null);
        if (outbox != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(outbox.getTenantId()),
                DynamoDbKeyProvider.outboxSk(id)
            );
            deleteItem(key);
        }
    }

    private Outbox mapToOutbox(Map<String, AttributeValue> item) {
        Outbox outbox = new Outbox();
        outbox.setId(getString(item, "id"));
        outbox.setTenantId(getString(item, "tenantId"));
        outbox.setEventType(getString(item, "eventType"));
        outbox.setAggregateType(getString(item, "aggregateType"));
        outbox.setAggregateId(getString(item, "aggregateId"));
        outbox.setPayload(getString(item, "payload"));
        String status = getString(item, "status");
        if (status != null) outbox.setStatus(Outbox.Status.valueOf(status));
        outbox.setRetryCount(getInt(item, "retryCount", 0));
        outbox.setMaxRetries(getInt(item, "maxRetries", 5));
        outbox.setNextAttemptAt(getInstant(item, "nextAttemptAt"));
        outbox.setLastAttemptAt(getInstant(item, "lastAttemptAt"));
        outbox.setLastError(getString(item, "lastError", null));
        outbox.setCreatedAt(getInstant(item, "createdAt"));
        return outbox;
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.s() != null ? v.s() : null;
    }

    private String getString(Map<String, AttributeValue> item, String key, String defaultValue) {
        String v = getString(item, key);
        return v != null && !v.isBlank() ? v : defaultValue;
    }

    private int getInt(Map<String, AttributeValue> item, String key, int defaultValue) {
        AttributeValue v = item.get(key);
        if (v != null && v.n() != null) return Integer.parseInt(v.n());
        return defaultValue;
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
