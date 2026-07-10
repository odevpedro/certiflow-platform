package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.Document;
import com.certiflow.domain.enumeration.DocumentStatus;
import com.certiflow.domain.repository.DocumentRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
public class DocumentRepositoryImpl extends DynamoDbRepository implements DocumentRepository {

    @Inject
    public DocumentRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public Document save(Document document) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.documentPk(document.getId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.documentSk()));
        item.put("entityType", AttributeValue.fromS("DOCUMENT"));
        item.put("id", AttributeValue.fromS(document.getId()));
        item.put("tenantId", AttributeValue.fromS(document.getTenantId()));
        item.put("supplierId", AttributeValue.fromS(document.getSupplierId()));
        item.put("requirementId", AttributeValue.fromS(document.getRequirementId()));
        item.put("categoryId", AttributeValue.fromS(document.getCategoryId()));
        item.put("filename", AttributeValue.fromS(document.getFilename()));
        item.put("s3Key", AttributeValue.fromS(document.getS3Key() != null ? document.getS3Key() : ""));
        item.put("fileSize", AttributeValue.fromN(String.valueOf(document.getFileSize())));
        item.put("contentType", AttributeValue.fromS(document.getContentType() != null ? document.getContentType() : ""));
        item.put("checksum", AttributeValue.fromS(document.getChecksum() != null ? document.getChecksum() : ""));
        item.put("currentVersion", AttributeValue.fromN(String.valueOf(document.getCurrentVersion())));
        item.put("status", AttributeValue.fromS(document.getStatus().name()));
        item.put("rejectionReason", AttributeValue.fromS(document.getRejectionReason() != null ? document.getRejectionReason() : ""));
        item.put("expiresAt", AttributeValue.fromS(document.getExpiresAt() != null ? document.getExpiresAt().toString() : ""));
        item.put("uploadedAt", AttributeValue.fromS(document.getUploadedAt() != null ? document.getUploadedAt().toString() : ""));
        item.put("uploadedBy", AttributeValue.fromS(document.getUploadedBy() != null ? document.getUploadedBy() : ""));
        item.put("reviewedAt", AttributeValue.fromS(document.getReviewedAt() != null ? document.getReviewedAt().toString() : ""));
        item.put("reviewedBy", AttributeValue.fromS(document.getReviewedBy() != null ? document.getReviewedBy() : ""));
        item.put("createdAt", AttributeValue.fromS(document.getCreatedAt() != null ? document.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(document.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(document.getUpdatedAt() != null ? document.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(document.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(document.getVersion())));

        item.put(GSI2_PK, AttributeValue.fromS(document.getId()));
        item.put(GSI2_SK, AttributeValue.fromS(document.getExpiresAt() != null ? document.getExpiresAt().toString() : ""));
        item.put(GSI5_PK, AttributeValue.fromS(document.getSupplierId()));
        item.put(GSI5_SK, AttributeValue.fromS(document.getId()));

        putItem(item);
        return document;
    }

    @Override
    public Optional<Document> findById(String id) {
        Map<String, AttributeValue> key = buildKey(
            DynamoDbKeyProvider.documentPk(id),
            DynamoDbKeyProvider.documentSk()
        );
        return getItemOpt(key).map(this::mapToDocument);
    }

    @Override
    public List<Document> findBySupplierId(String supplierId) {
        List<Map<String, AttributeValue>> items = query(GSI5_PK, supplierId, GSI5_NAME);
        return items.stream().map(this::mapToDocument).collect(Collectors.toList());
    }

    @Override
    public List<Document> findByTenantId(String tenantId) {
        return scanWithFilter("tenantId = :tid AND entityType = :et",
            Map.of(),
            Map.of(":tid", AttributeValue.fromS(tenantId), ":et", AttributeValue.fromS("DOCUMENT")))
            .stream().map(this::mapToDocument).collect(Collectors.toList());
    }

    @Override
    public List<Document> findByRequirementId(String requirementId) {
        return scanWithFilter("requirementId = :rid AND entityType = :et",
            Map.of(),
            Map.of(":rid", AttributeValue.fromS(requirementId), ":et", AttributeValue.fromS("DOCUMENT")))
            .stream().map(this::mapToDocument).collect(Collectors.toList());
    }

    @Override
    public List<Document> findBySupplierIdAndRequirementId(String supplierId, String requirementId) {
        return findBySupplierId(supplierId).stream()
            .filter(d -> requirementId.equals(d.getRequirementId()))
            .collect(Collectors.toList());
    }

    @Override
    public List<Document> findByStatus(DocumentStatus status) {
        return scanWithFilter("status = :st AND entityType = :et",
            Map.of(),
            Map.of(":st", AttributeValue.fromS(status.name()), ":et", AttributeValue.fromS("DOCUMENT")))
            .stream().map(this::mapToDocument).collect(Collectors.toList());
    }

    @Override
    public List<Document> findExpiringDocuments(Instant from, Instant to) {
        return scanWithFilter("expiresAt >= :from AND expiresAt <= :to AND entityType = :et",
            Map.of(),
            Map.of(":from", AttributeValue.fromS(from.toString()),
                   ":to", AttributeValue.fromS(to.toString()),
                   ":et", AttributeValue.fromS("DOCUMENT")))
            .stream().map(this::mapToDocument).collect(Collectors.toList());
    }

    @Override
    public List<Document> findExpiredDocuments(Instant before) {
        return scanWithFilter("expiresAt <= :before AND expiresAt <> :empty AND entityType = :et",
            Map.of(),
            Map.of(":before", AttributeValue.fromS(before.toString()),
                   ":empty", AttributeValue.fromS(""),
                   ":et", AttributeValue.fromS("DOCUMENT")))
            .stream().map(this::mapToDocument).collect(Collectors.toList());
    }

    @Override
    public long countByTenantId(String tenantId) {
        return findByTenantId(tenantId).size();
    }

    @Override
    public void deleteById(String id) {
        Map<String, AttributeValue> key = buildKey(
            DynamoDbKeyProvider.documentPk(id),
            DynamoDbKeyProvider.documentSk()
        );
        deleteItem(key);
    }

    private Document mapToDocument(Map<String, AttributeValue> item) {
        Document doc = new Document();
        doc.setId(getString(item, "id"));
        doc.setTenantId(getString(item, "tenantId"));
        doc.setSupplierId(getString(item, "supplierId"));
        doc.setRequirementId(getString(item, "requirementId"));
        doc.setCategoryId(getString(item, "categoryId"));
        doc.setFilename(getString(item, "filename"));
        doc.setS3Key(getString(item, "s3Key", null));
        doc.setFileSize(getLong(item, "fileSize", 0));
        doc.setContentType(getString(item, "contentType", null));
        doc.setChecksum(getString(item, "checksum", null));
        doc.setCurrentVersion(getInt(item, "currentVersion", 1));
        String status = getString(item, "status");
        if (status != null) doc.setStatus(DocumentStatus.valueOf(status));
        doc.setRejectionReason(getString(item, "rejectionReason", null));
        doc.setExpiresAt(getInstant(item, "expiresAt"));
        doc.setUploadedAt(getInstant(item, "uploadedAt"));
        doc.setUploadedBy(getString(item, "uploadedBy", null));
        doc.setReviewedAt(getInstant(item, "reviewedAt"));
        doc.setReviewedBy(getString(item, "reviewedBy", null));
        doc.setCreatedAt(getInstant(item, "createdAt"));
        doc.setCreatedBy(getString(item, "createdBy"));
        doc.setUpdatedAt(getInstant(item, "updatedAt"));
        doc.setUpdatedBy(getString(item, "updatedBy"));
        doc.setVersion(getInt(item, "version", 0));
        return doc;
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
