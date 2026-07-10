package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.ReviewDecision;
import com.certiflow.domain.entity.ReviewTask;
import com.certiflow.domain.enumeration.ReviewTaskStatus;
import com.certiflow.domain.repository.ReviewTaskRepository;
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
public class ReviewTaskRepositoryImpl extends DynamoDbRepository implements ReviewTaskRepository {

    @Inject
    public ReviewTaskRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public ReviewTask save(ReviewTask task) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(task.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.reviewTaskPk(task.getId())));
        item.put("entityType", AttributeValue.fromS("REVIEW_TASK"));
        item.put("id", AttributeValue.fromS(task.getId()));
        item.put("tenantId", AttributeValue.fromS(task.getTenantId()));
        item.put("documentId", AttributeValue.fromS(task.getDocumentId()));
        item.put("supplierId", AttributeValue.fromS(task.getSupplierId()));
        item.put("assignedTo", AttributeValue.fromS(task.getAssignedTo() != null ? task.getAssignedTo() : ""));
        item.put("assignedBy", AttributeValue.fromS(task.getAssignedBy() != null ? task.getAssignedBy() : ""));
        item.put("status", AttributeValue.fromS(task.getStatus().name()));

        if (task.getDecision() != null) {
            Map<String, AttributeValue> decisionMap = new HashMap<>();
            decisionMap.put("decision", AttributeValue.fromS(task.getDecision().decision().name()));
            if (task.getDecision().reason() != null) {
                decisionMap.put("reason", AttributeValue.fromS(task.getDecision().reason()));
            }
            decisionMap.put("decidedBy", AttributeValue.fromS(task.getDecision().decidedBy()));
            decisionMap.put("decidedAt", AttributeValue.fromS(task.getDecision().decidedAt().toString()));
            item.put("decision", AttributeValue.fromM(decisionMap));
        }

        item.put("notes", AttributeValue.fromS(task.getNotes() != null ? task.getNotes() : ""));
        item.put("assignedAt", AttributeValue.fromS(task.getAssignedAt() != null ? task.getAssignedAt().toString() : ""));
        item.put("completedAt", AttributeValue.fromS(task.getCompletedAt() != null ? task.getCompletedAt().toString() : ""));
        item.put("createdAt", AttributeValue.fromS(task.getCreatedAt() != null ? task.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(task.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(task.getUpdatedAt() != null ? task.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(task.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(task.getVersion())));

        item.put(GSI1_PK, AttributeValue.fromS(task.getTenantId()));
        item.put(GSI1_SK, AttributeValue.fromS(task.getStatus().name()));
        item.put(GSI3_PK, AttributeValue.fromS(task.getTenantId()));
        item.put(GSI3_SK, AttributeValue.fromS(task.getAssignedTo() != null ? task.getAssignedTo() : ""));
        item.put(GSI4_PK, AttributeValue.fromS(task.getTenantId()));
        item.put(GSI4_SK, AttributeValue.fromS(task.getStatus().name()));

        putItem(item);
        return task;
    }

    @Override
    public Optional<ReviewTask> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("REVIEW_TASK")))
            .stream().findFirst().map(this::mapToTask);
    }

    @Override
    public List<ReviewTask> findByTenantId(String tenantId) {
        return query(DynamoDbKeyProvider.tenantPk(tenantId)).stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                return sk.startsWith("REVIEW_TASK#");
            })
            .map(this::mapToTask)
            .collect(Collectors.toList());
    }

    @Override
    public List<ReviewTask> findByDocumentId(String documentId) {
        return scanWithFilter("documentId = :did AND entityType = :et",
            Map.of(),
            Map.of(":did", AttributeValue.fromS(documentId), ":et", AttributeValue.fromS("REVIEW_TASK")))
            .stream().map(this::mapToTask).collect(Collectors.toList());
    }

    @Override
    public List<ReviewTask> findByAssignedTo(String userId) {
        return scanWithFilter("assignedTo = :uid AND entityType = :et",
            Map.of(),
            Map.of(":uid", AttributeValue.fromS(userId), ":et", AttributeValue.fromS("REVIEW_TASK")))
            .stream().map(this::mapToTask).collect(Collectors.toList());
    }

    @Override
    public List<ReviewTask> findByStatus(ReviewTaskStatus status) {
        return scanWithFilter("status = :st AND entityType = :et",
            Map.of(),
            Map.of(":st", AttributeValue.fromS(status.name()), ":et", AttributeValue.fromS("REVIEW_TASK")))
            .stream().map(this::mapToTask).collect(Collectors.toList());
    }

    @Override
    public List<ReviewTask> findByTenantIdAndStatus(String tenantId, ReviewTaskStatus status) {
        Map<String, String> ean = new HashMap<>();
        ean.put("#pk", GSI1_PK);
        ean.put("#sk", GSI1_SK);
        Map<String, AttributeValue> eav = new HashMap<>();
        eav.put(":pk", AttributeValue.fromS(tenantId));
        eav.put(":sk", AttributeValue.fromS(status.name()));

        var response = dynamoDbClient.query(
            software.amazon.awssdk.services.dynamodb.model.QueryRequest.builder()
                .tableName(TABLE_NAME)
                .indexName(GSI1_NAME)
                .keyConditionExpression("#pk = :pk AND #sk = :sk")
                .expressionAttributeNames(ean)
                .expressionAttributeValues(eav)
                .build()
        );
        return response.items().stream().map(this::mapToTask).collect(Collectors.toList());
    }

    @Override
    public long countByTenantId(String tenantId) {
        return findByTenantId(tenantId).size();
    }

    @Override
    public long countCompletedByTenantIdInPeriod(String tenantId, Instant from, Instant to) {
        return findByTenantId(tenantId).stream()
            .filter(t -> t.getCompletedAt() != null
                && !t.getCompletedAt().isBefore(from)
                && !t.getCompletedAt().isAfter(to))
            .count();
    }

    @Override
    public void deleteById(String id) {
        ReviewTask task = findById(id).orElse(null);
        if (task != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(task.getTenantId()),
                DynamoDbKeyProvider.reviewTaskPk(id)
            );
            deleteItem(key);
        }
    }

    private ReviewTask mapToTask(Map<String, AttributeValue> item) {
        ReviewTask task = new ReviewTask();
        task.setId(getString(item, "id"));
        task.setTenantId(getString(item, "tenantId"));
        task.setDocumentId(getString(item, "documentId"));
        task.setSupplierId(getString(item, "supplierId"));
        task.setAssignedTo(getString(item, "assignedTo", null));
        task.setAssignedBy(getString(item, "assignedBy", null));
        String status = getString(item, "status");
        if (status != null) task.setStatus(ReviewTaskStatus.valueOf(status));

        AttributeValue decisionAV = item.get("decision");
        if (decisionAV != null && decisionAV.hasM()) {
            Map<String, AttributeValue> dm = decisionAV.m();
            String decisionStr = getString(dm, "decision");
            if (decisionStr != null) {
                ReviewDecision.Decision decision = ReviewDecision.Decision.valueOf(decisionStr);
                String reason = getString(dm, "reason");
                String decidedBy = getString(dm, "decidedBy");
                Instant decidedAt = getInstant(dm, "decidedAt");
                if (decidedBy != null && decidedAt != null) {
                    if (decision == ReviewDecision.Decision.APPROVED) {
                        task.setDecision(ReviewDecision.approve(decidedBy, decidedAt));
                    } else if (decision == ReviewDecision.Decision.REJECTED) {
                        task.setDecision(ReviewDecision.reject(reason != null ? reason : "No reason provided", decidedBy, decidedAt));
                    }
                }
            }
        }

        task.setNotes(getString(item, "notes", null));
        task.setAssignedAt(getInstant(item, "assignedAt"));
        task.setCompletedAt(getInstant(item, "completedAt"));
        task.setCreatedAt(getInstant(item, "createdAt"));
        task.setCreatedBy(getString(item, "createdBy"));
        task.setUpdatedAt(getInstant(item, "updatedAt"));
        task.setUpdatedBy(getString(item, "updatedBy"));
        task.setVersion(getInt(item, "version", 0));
        return task;
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.s() != null ? v.s() : null;
    }

    private String getString(Map<String, AttributeValue> item, String key, String defaultValue) {
        String v = getString(item, key);
        return v != null && !v.isBlank() ? v : defaultValue;
    }

    private String getString(Map<String, String> item, String key) {
        return item.get(key);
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
