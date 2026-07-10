package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.ComplianceSnapshot;
import com.certiflow.domain.enumeration.ComplianceStatus;
import com.certiflow.domain.repository.ComplianceSnapshotRepository;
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
public class ComplianceSnapshotRepositoryImpl extends DynamoDbRepository implements ComplianceSnapshotRepository {

    @Inject
    public ComplianceSnapshotRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public ComplianceSnapshot save(ComplianceSnapshot snapshot) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(snapshot.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.compliancePk(snapshot.getId())));
        item.put("entityType", AttributeValue.fromS("COMPLIANCE_SNAPSHOT"));
        item.put("id", AttributeValue.fromS(snapshot.getId()));
        item.put("tenantId", AttributeValue.fromS(snapshot.getTenantId()));
        item.put("supplierId", AttributeValue.fromS(snapshot.getSupplierId()));
        item.put("status", AttributeValue.fromS(snapshot.getStatus().name()));
        item.put("score", AttributeValue.fromN(String.valueOf(snapshot.getScore())));
        item.put("totalRequirements", AttributeValue.fromN(String.valueOf(snapshot.getTotalRequirements())));
        item.put("fulfilledRequirements", AttributeValue.fromN(String.valueOf(snapshot.getFulfilledRequirements())));
        item.put("pendingRequirements", AttributeValue.fromN(String.valueOf(snapshot.getPendingRequirements())));
        item.put("expiredRequirements", AttributeValue.fromN(String.valueOf(snapshot.getExpiredRequirements())));
        item.put("nonCompliantRequirements", AttributeValue.fromN(String.valueOf(snapshot.getNonCompliantRequirements())));
        item.put("calculatedAt", AttributeValue.fromS(snapshot.getCalculatedAt() != null ? snapshot.getCalculatedAt().toString() : ""));
        item.put("createdAt", AttributeValue.fromS(snapshot.getCreatedAt() != null ? snapshot.getCreatedAt().toString() : ""));

        item.put(GSI4_PK, AttributeValue.fromS(snapshot.getTenantId()));
        item.put(GSI4_SK, AttributeValue.fromS(snapshot.getStatus().name()));
        item.put(GSI5_PK, AttributeValue.fromS(snapshot.getSupplierId()));
        item.put(GSI5_SK, AttributeValue.fromS(snapshot.getId()));

        putItem(item);
        return snapshot;
    }

    @Override
    public Optional<ComplianceSnapshot> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("COMPLIANCE_SNAPSHOT")))
            .stream().findFirst().map(this::mapToSnapshot);
    }

    @Override
    public Optional<ComplianceSnapshot> findLatestBySupplierId(String supplierId) {
        List<Map<String, AttributeValue>> items = query(GSI5_PK, supplierId, GSI5_NAME);
        return items.stream()
            .map(this::mapToSnapshot)
            .max((a, b) -> a.getCalculatedAt().compareTo(b.getCalculatedAt()));
    }

    @Override
    public List<ComplianceSnapshot> findByTenantId(String tenantId) {
        return scanWithFilter("tenantId = :tid AND entityType = :et",
            Map.of(),
            Map.of(":tid", AttributeValue.fromS(tenantId), ":et", AttributeValue.fromS("COMPLIANCE_SNAPSHOT")))
            .stream().map(this::mapToSnapshot).collect(Collectors.toList());
    }

    @Override
    public List<ComplianceSnapshot> findBySupplierIdOrderByCalculatedAtDesc(String supplierId) {
        List<Map<String, AttributeValue>> items = query(GSI5_PK, supplierId, GSI5_NAME);
        return items.stream()
            .map(this::mapToSnapshot)
            .sorted((a, b) -> b.getCalculatedAt().compareTo(a.getCalculatedAt()))
            .collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        ComplianceSnapshot snap = findById(id).orElse(null);
        if (snap != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(snap.getTenantId()),
                DynamoDbKeyProvider.compliancePk(id)
            );
            deleteItem(key);
        }
    }

    private ComplianceSnapshot mapToSnapshot(Map<String, AttributeValue> item) {
        ComplianceSnapshot snap = new ComplianceSnapshot();
        snap.setId(getString(item, "id"));
        snap.setTenantId(getString(item, "tenantId"));
        snap.setSupplierId(getString(item, "supplierId"));
        String status = getString(item, "status");
        if (status != null) snap.setStatus(ComplianceStatus.valueOf(status));
        snap.setScore(getDouble(item, "score", 0.0));
        snap.setTotalRequirements(getInt(item, "totalRequirements", 0));
        snap.setFulfilledRequirements(getInt(item, "fulfilledRequirements", 0));
        snap.setPendingRequirements(getInt(item, "pendingRequirements", 0));
        snap.setExpiredRequirements(getInt(item, "expiredRequirements", 0));
        snap.setNonCompliantRequirements(getInt(item, "nonCompliantRequirements", 0));
        snap.setCalculatedAt(getInstant(item, "calculatedAt"));
        snap.setCreatedAt(getInstant(item, "createdAt"));
        return snap;
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.s() != null ? v.s() : null;
    }

    private int getInt(Map<String, AttributeValue> item, String key, int defaultValue) {
        AttributeValue v = item.get(key);
        if (v != null && v.n() != null) return Integer.parseInt(v.n());
        return defaultValue;
    }

    private double getDouble(Map<String, AttributeValue> item, String key, double defaultValue) {
        AttributeValue v = item.get(key);
        if (v != null && v.n() != null) return Double.parseDouble(v.n());
        return defaultValue;
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
