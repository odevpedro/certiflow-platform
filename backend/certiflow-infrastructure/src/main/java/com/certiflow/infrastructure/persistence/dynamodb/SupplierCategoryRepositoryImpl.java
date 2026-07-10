package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.SupplierCategory;
import com.certiflow.domain.repository.SupplierCategoryRepository;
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
public class SupplierCategoryRepositoryImpl extends DynamoDbRepository implements SupplierCategoryRepository {

    @Inject
    public SupplierCategoryRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public SupplierCategory save(SupplierCategory category) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(category.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.categorySk(category.getId())));
        item.put("entityType", AttributeValue.fromS("SUPPLIER_CATEGORY"));
        item.put("id", AttributeValue.fromS(category.getId()));
        item.put("tenantId", AttributeValue.fromS(category.getTenantId()));
        item.put("name", AttributeValue.fromS(category.getName()));
        item.put("description", AttributeValue.fromS(category.getDescription()));
        item.put("isActive", AttributeValue.fromBool(category.isActive()));
        item.put("createdAt", AttributeValue.fromS(category.getCreatedAt() != null ? category.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(category.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(category.getUpdatedAt() != null ? category.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(category.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(category.getVersion())));
        putItem(item);
        return category;
    }

    @Override
    public Optional<SupplierCategory> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("SUPPLIER_CATEGORY")))
            .stream().findFirst().map(this::mapToCategory);
    }

    @Override
    public List<SupplierCategory> findByTenantId(String tenantId) {
        return query(DynamoDbKeyProvider.tenantPk(tenantId)).stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                return sk.startsWith("CATEGORY#");
            })
            .map(this::mapToCategory)
            .collect(Collectors.toList());
    }

    @Override
    public List<SupplierCategory> findByTenantIdAndActive(String tenantId, boolean active) {
        return findByTenantId(tenantId).stream()
            .filter(c -> c.isActive() == active)
            .collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        SupplierCategory cat = findById(id).orElse(null);
        if (cat != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(cat.getTenantId()),
                DynamoDbKeyProvider.categorySk(id)
            );
            deleteItem(key);
        }
    }

    private SupplierCategory mapToCategory(Map<String, AttributeValue> item) {
        SupplierCategory cat = new SupplierCategory();
        cat.setId(getString(item, "id"));
        cat.setTenantId(getString(item, "tenantId"));
        cat.setName(getString(item, "name"));
        cat.setDescription(getString(item, "description"));
        cat.setActive(getBoolean(item, "isActive"));
        cat.setCreatedAt(getInstant(item, "createdAt"));
        cat.setCreatedBy(getString(item, "createdBy"));
        cat.setUpdatedAt(getInstant(item, "updatedAt"));
        cat.setUpdatedBy(getString(item, "updatedBy"));
        cat.setVersion(getInt(item, "version", 0));
        return cat;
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

    private boolean getBoolean(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.bool() != null && v.bool();
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
