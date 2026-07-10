package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.DocumentRequirement;
import com.certiflow.domain.repository.DocumentRequirementRepository;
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
public class DocumentRequirementRepositoryImpl extends DynamoDbRepository implements DocumentRequirementRepository {

    @Inject
    public DocumentRequirementRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public DocumentRequirement save(DocumentRequirement requirement) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(requirement.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.requirementSk(requirement.getId())));
        item.put("entityType", AttributeValue.fromS("DOCUMENT_REQUIREMENT"));
        item.put("id", AttributeValue.fromS(requirement.getId()));
        item.put("tenantId", AttributeValue.fromS(requirement.getTenantId()));
        item.put("categoryId", AttributeValue.fromS(requirement.getCategoryId()));
        item.put("name", AttributeValue.fromS(requirement.getName()));
        item.put("description", AttributeValue.fromS(requirement.getDescription()));
        item.put("isRequired", AttributeValue.fromBool(requirement.isRequired()));

        if (requirement.getAllowedContentTypes() != null && !requirement.getAllowedContentTypes().isEmpty()) {
            item.put("allowedContentTypes", AttributeValue.fromL(
                requirement.getAllowedContentTypes().stream().map(AttributeValue::fromS).collect(Collectors.toList())));
        }

        item.put("maxFileSizeMB", AttributeValue.fromN(String.valueOf(requirement.getMaxFileSizeMB())));
        item.put("validityDays", AttributeValue.fromN(requirement.getValidityDays() != null ? String.valueOf(requirement.getValidityDays()) : "0"));
        item.put("requiresValidation", AttributeValue.fromBool(requirement.isRequiresValidation()));
        item.put("createdAt", AttributeValue.fromS(requirement.getCreatedAt() != null ? requirement.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(requirement.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(requirement.getUpdatedAt() != null ? requirement.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(requirement.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(requirement.getVersion())));
        putItem(item);
        return requirement;
    }

    @Override
    public Optional<DocumentRequirement> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("DOCUMENT_REQUIREMENT")))
            .stream().findFirst().map(this::mapToRequirement);
    }

    @Override
    public List<DocumentRequirement> findByCategoryId(String categoryId) {
        return scanWithFilter("categoryId = :catId AND entityType = :et",
            Map.of(),
            Map.of(":catId", AttributeValue.fromS(categoryId), ":et", AttributeValue.fromS("DOCUMENT_REQUIREMENT")))
            .stream().map(this::mapToRequirement).collect(Collectors.toList());
    }

    @Override
    public List<DocumentRequirement> findByTenantId(String tenantId) {
        return query(DynamoDbKeyProvider.tenantPk(tenantId)).stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                return sk.startsWith("REQUIREMENT#");
            })
            .map(this::mapToRequirement)
            .collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        DocumentRequirement req = findById(id).orElse(null);
        if (req != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(req.getTenantId()),
                DynamoDbKeyProvider.requirementSk(id)
            );
            deleteItem(key);
        }
    }

    private DocumentRequirement mapToRequirement(Map<String, AttributeValue> item) {
        DocumentRequirement req = new DocumentRequirement();
        req.setId(getString(item, "id"));
        req.setTenantId(getString(item, "tenantId"));
        req.setCategoryId(getString(item, "categoryId"));
        req.setName(getString(item, "name"));
        req.setDescription(getString(item, "description"));
        req.setRequired(getBoolean(item, "isRequired"));

        List<String> contentTypes = new java.util.ArrayList<>();
        AttributeValue ctAV = item.get("allowedContentTypes");
        if (ctAV != null && ctAV.hasL()) {
            for (AttributeValue v : ctAV.l()) {
                if (v.s() != null) contentTypes.add(v.s());
            }
        }
        if (!contentTypes.isEmpty()) req.setAllowedContentTypes(contentTypes);

        req.setMaxFileSizeMB(getInt(item, "maxFileSizeMB", 10));
        req.setValidityDays(getInt(item, "validityDays", 0));
        req.setRequiresValidation(getBoolean(item, "requiresValidation"));
        req.setCreatedAt(getInstant(item, "createdAt"));
        req.setCreatedBy(getString(item, "createdBy"));
        req.setUpdatedAt(getInstant(item, "updatedAt"));
        req.setUpdatedBy(getString(item, "updatedBy"));
        req.setVersion(getInt(item, "version", 0));
        return req;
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
