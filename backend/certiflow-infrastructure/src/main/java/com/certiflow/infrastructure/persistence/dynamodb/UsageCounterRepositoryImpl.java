package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.UsageCounter;
import com.certiflow.domain.repository.UsageCounterRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
public class UsageCounterRepositoryImpl extends DynamoDbRepository implements UsageCounterRepository {

    @Inject
    public UsageCounterRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public UsageCounter save(UsageCounter counter) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(counter.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.usageCounterSk(counter.getMetricType().name())));
        item.put("entityType", AttributeValue.fromS("USAGE_COUNTER"));
        item.put("id", AttributeValue.fromS(counter.getId()));
        item.put("tenantId", AttributeValue.fromS(counter.getTenantId()));
        item.put("metricType", AttributeValue.fromS(counter.getMetricType().name()));
        item.put("currentValue", AttributeValue.fromN(String.valueOf(counter.getCurrentValue())));
        item.put("limitValue", AttributeValue.fromN(String.valueOf(counter.getLimitValue())));
        item.put("period", AttributeValue.fromS(counter.getPeriod()));
        item.put("periodKey", AttributeValue.fromS(counter.getPeriodKey()));
        item.put("lastUpdatedAt", AttributeValue.fromS(counter.getLastUpdatedAt() != null ? counter.getLastUpdatedAt().toString() : ""));
        item.put("createdAt", AttributeValue.fromS(counter.getCreatedAt() != null ? counter.getCreatedAt().toString() : ""));
        putItem(item);
        return counter;
    }

    @Override
    public Optional<UsageCounter> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("USAGE_COUNTER")))
            .stream().findFirst().map(this::mapToCounter);
    }

    @Override
    public Optional<UsageCounter> findByTenantIdAndMetricTypeAndPeriodKey(String tenantId, UsageCounter.MetricType metricType, String periodKey) {
        List<Map<String, AttributeValue>> items = query(DynamoDbKeyProvider.tenantPk(tenantId));
        return items.stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                String mt = item.get("metricType") != null ? item.get("metricType").s() : "";
                String pk2 = item.get("periodKey") != null ? item.get("periodKey").s() : "";
                return sk.equals(DynamoDbKeyProvider.usageCounterSk(metricType.name()))
                    && pk2.equals(periodKey);
            })
            .findFirst()
            .map(this::mapToCounter);
    }

    @Override
    public List<UsageCounter> findByTenantId(String tenantId) {
        return query(DynamoDbKeyProvider.tenantPk(tenantId)).stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                return sk.startsWith("USAGE#");
            })
            .map(this::mapToCounter)
            .collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        UsageCounter counter = findById(id).orElse(null);
        if (counter != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(counter.getTenantId()),
                DynamoDbKeyProvider.usageCounterSk(counter.getMetricType().name())
            );
            deleteItem(key);
        }
    }

    private UsageCounter mapToCounter(Map<String, AttributeValue> item) {
        UsageCounter counter = new UsageCounter();
        counter.setId(getString(item, "id"));
        counter.setTenantId(getString(item, "tenantId"));
        String mt = getString(item, "metricType");
        if (mt != null) counter.setMetricType(UsageCounter.MetricType.valueOf(mt));
        counter.setCurrentValue(getLong(item, "currentValue", 0));
        counter.setLimitValue(getLong(item, "limitValue", 0));
        counter.setPeriod(getString(item, "period"));
        counter.setPeriodKey(getString(item, "periodKey"));
        counter.setLastUpdatedAt(getInstant(item, "lastUpdatedAt"));
        counter.setCreatedAt(getInstant(item, "createdAt"));
        return counter;
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.s() != null ? v.s() : null;
    }

    private long getLong(Map<String, AttributeValue> item, String key, long defaultValue) {
        AttributeValue v = item.get(key);
        if (v != null && v.n() != null) return Long.parseLong(v.n());
        return defaultValue;
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
