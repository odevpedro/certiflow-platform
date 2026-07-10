package com.certiflow.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.certiflow.config.LambdaConfig;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class ComplianceHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(ComplianceHandler.class);

    private final DynamoDbClient dynamoDb;
    private final EventBridgeClient eventBridge;
    private final SqsClient sqs;
    private final ObjectMapper mapper;
    private final String requirementsTable;
    private final String documentsTable;
    private final String documentVersionsTable;
    private final String suppliersTable;
    private final String complianceSnapshotsTable;
    private final String notificationsQueueUrl;
    private final String eventBusName;
    private final int maxNonCompliantDays;

    public ComplianceHandler() {
        var config = LambdaConfig.load();
        this.dynamoDb = config.dynamoDbClient();
        this.eventBridge = config.eventBridgeClient();
        this.sqs = config.sqsClient();
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.requirementsTable = envOrDefault("REQUIREMENTS_TABLE", "certiflow-requirements");
        this.documentsTable = envOrDefault("DOCUMENTS_TABLE", "certiflow-documents");
        this.documentVersionsTable = envOrDefault("DOCUMENT_VERSIONS_TABLE", "certiflow-document-versions");
        this.suppliersTable = envOrDefault("SUPPLIERS_TABLE", "certiflow-suppliers");
        this.complianceSnapshotsTable = envOrDefault("COMPLIANCE_SNAPSHOTS_TABLE", "certiflow-compliance-snapshots");
        this.notificationsQueueUrl = envOrDefault("NOTIFICATIONS_QUEUE_URL", "");
        this.eventBusName = envOrDefault("EVENT_BUS_NAME", "certiflow-events");
        this.maxNonCompliantDays = Integer.parseInt(envOrDefault("MAX_NON_COMPLIANT_DAYS", "30"));
    }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> input, Context context) {
        var tenantId = stringVal(input, "tenantId");
        var supplierId = stringVal(input, "supplierId");

        log.info("Recalculating compliance for tenant={} supplier={}", tenantId, supplierId);

        if (tenantId == null || supplierId == null) {
            return errorResult("Missing tenantId or supplierId", input);
        }

        try {
            var supplier = getSupplier(tenantId, supplierId);
            if (supplier == null) {
                return errorResult("Supplier not found: " + supplierId, input);
            }

            var currentStatus = getStringAttr(supplier, "status");
            if ("BLOCKED".equals(currentStatus)) {
                log.info("Supplier {} is BLOCKED, recording snapshot with BLOCKED status", supplierId);
                var snapshot = createComplianceSnapshot(tenantId, supplierId, 0.0, "BLOCKED",
                        List.of("Supplier is blocked"), currentStatus);
                return buildSuccessResult(input, "BLOCKED", 0.0, snapshot);
            }

            var category = getStringAttr(supplier, "category");
            var requirements = fetchRequirements(tenantId, category);
            var supplierDocs = fetchSupplierDocuments(tenantId, supplierId);

            var score = calculateScore(requirements, supplierDocs);
            var status = determineComplianceStatus(requirements, supplierDocs, score);

            var warnings = new ArrayList<String>();
            if (score < 1.0) {
                warnings.add("Compliance score is " + String.format("%.2f", score));
            }
            for (var req : requirements) {
                var reqType = getStringAttr(req, "documentType");
                var isCritical = "CRITICAL".equals(getStringAttr(req, "requirementType"));
                var matched = findMatchingDoc(supplierDocs, reqType);
                if (matched == null && isCritical) {
                    warnings.add("Missing critical document: " + reqType);
                } else if (matched != null) {
                    var docStatus = getStringAttr(matched, "status");
                    if ("EXPIRED".equals(docStatus)) {
                        warnings.add("Expired document: " + reqType);
                    } else if ("BLOCKED".equals(docStatus)) {
                        warnings.add("Blocked document: " + reqType);
                    }
                }
            }

            var previousStatus = getStringAttr(supplier, "complianceStatus");
            var snapshot = createComplianceSnapshot(tenantId, supplierId, score, status, warnings, previousStatus);

            updateSupplierCompliance(tenantId, supplierId, status, score);

            var statusChanged = previousStatus != null && !previousStatus.equals(status);
            publishComplianceRecalculated(tenantId, supplierId, score, status, snapshot);

            if (statusChanged) {
                publishComplianceStatusChanged(tenantId, supplierId, previousStatus, status, snapshot);
                sendNotification(tenantId, supplierId, previousStatus, status);
                handleAutoBlock(tenantId, supplierId, status, supplier);
            }

            return buildSuccessResult(input, status, score, snapshot);
        } catch (Exception e) {
            log.error("Compliance recalculation failed: {}", e.getMessage(), e);
            return errorResult("Compliance recalculation failed: " + e.getMessage(), input);
        }
    }

    Map<String, AttributeValue> getSupplier(String tenantId, String supplierId) {
        var request = GetItemRequest.builder()
                .tableName(suppliersTable)
                .key(Map.of(
                        "tenantId", AttributeValue.builder().s(tenantId).build(),
                        "supplierId", AttributeValue.builder().s(supplierId).build()
                ))
                .build();
        var response = dynamoDb.getItem(request);
        return response.hasItem() ? response.item() : null;
    }

    List<Map<String, AttributeValue>> fetchRequirements(String tenantId, String category) {
        var results = new ArrayList<Map<String, AttributeValue>>();
        Map<String, AttributeValue> lastKey = null;

        do {
            var builder = QueryRequest.builder()
                    .tableName(requirementsTable)
                    .keyConditionExpression("tenantId = :tid")
                    .expressionAttributeValues(Map.of(
                            ":tid", AttributeValue.builder().s(tenantId).build()
                    ));

            if (category != null) {
                builder = builder
                        .filterExpression("category = :cat OR attribute_not_exists(category)")
                        .expressionAttributeValues(Map.of(
                                ":tid", AttributeValue.builder().s(tenantId).build(),
                                ":cat", AttributeValue.builder().s(category).build()
                        ));
            }

            if (lastKey != null) {
                builder = builder.exclusiveStartKey(lastKey);
            }

            var response = dynamoDb.query(builder.build());
            results.addAll(response.items());
            lastKey = response.lastEvaluatedKey();
        } while (lastKey != null && !lastKey.isEmpty());

        return results;
    }

    List<Map<String, AttributeValue>> fetchSupplierDocuments(String tenantId, String supplierId) {
        var results = new ArrayList<Map<String, AttributeValue>>();
        Map<String, AttributeValue> lastKey = null;

        do {
            var builder = QueryRequest.builder()
                    .tableName(documentsTable)
                    .indexName("supplier-index")
                    .keyConditionExpression("supplierId = :sid")
                    .expressionAttributeValues(Map.of(
                            ":sid", AttributeValue.builder().s(supplierId).build()
                    ));

            if (lastKey != null) {
                builder = builder.exclusiveStartKey(lastKey);
            }

            try {
                var response = dynamoDb.query(builder.build());
                for (var item : response.items()) {
                    if (tenantId.equals(getStringAttr(item, "tenantId"))) {
                        results.add(item);
                    }
                }
                lastKey = response.lastEvaluatedKey();
            } catch (Exception e) {
                log.warn("Error querying supplier documents: {}", e.getMessage());
                break;
            }
        } while (lastKey != null && !lastKey.isEmpty());

        return results;
    }

    double calculateScore(List<Map<String, AttributeValue>> requirements,
                          List<Map<String, AttributeValue>> supplierDocs) {
        if (requirements.isEmpty()) {
            return 1.0;
        }

        var approvedCount = 0;
        var matchedCount = 0;

        for (var req : requirements) {
            var reqType = getStringAttr(req, "documentType");
            var isRequired = "REQUIRED".equals(getStringAttr(req, "requirementType"))
                    || "CRITICAL".equals(getStringAttr(req, "requirementType"));

            if (!isRequired) continue;

            var matched = findMatchingDoc(supplierDocs, reqType);
            if (matched != null) {
                matchedCount++;
                if ("APPROVED".equals(getStringAttr(matched, "status"))) {
                    approvedCount++;
                }
            }
        }

        return matchedCount > 0 ? (double) approvedCount / matchedCount : 0.0;
    }

    String determineComplianceStatus(List<Map<String, AttributeValue>> requirements,
                                     List<Map<String, AttributeValue>> supplierDocs,
                                     double score) {
        var hasMissingCritical = false;
        var hasExpired = false;
        var hasBlocked = false;

        for (var req : requirements) {
            var reqType = getStringAttr(req, "documentType");
            var isCritical = "CRITICAL".equals(getStringAttr(req, "requirementType"));

            var matched = findMatchingDoc(supplierDocs, reqType);
            if (matched == null && isCritical) {
                hasMissingCritical = true;
            } else if (matched != null) {
                var docStatus = getStringAttr(matched, "status");
                if ("EXPIRED".equals(docStatus)) hasExpired = true;
                if ("BLOCKED".equals(docStatus)) hasBlocked = true;
            }
        }

        if (hasBlocked || hasMissingCritical) {
            return "NON_COMPLIANT";
        }
        if (score >= 1.0 && !hasExpired) {
            return "COMPLIANT";
        }
        return "WARNING";
    }

    Map<String, AttributeValue> findMatchingDoc(List<Map<String, AttributeValue>> docs, String docType) {
        for (var doc : docs) {
            if (docType.equals(getStringAttr(doc, "documentType"))) {
                return doc;
            }
        }
        return null;
    }

    String createComplianceSnapshot(String tenantId, String supplierId, double score,
                                     String status, List<String> warnings, String previousStatus) {
        var snapshotId = UUID.randomUUID().toString();
        var now = Instant.now();

        var item = new HashMap<String, AttributeValue>();
        item.put("tenantId", AttributeValue.builder().s(tenantId).build());
        item.put("snapshotId", AttributeValue.builder().s(snapshotId).build());
        item.put("supplierId", AttributeValue.builder().s(supplierId).build());
        item.put("score", AttributeValue.builder().n(String.valueOf(score)).build());
        item.put("status", AttributeValue.builder().s(status).build());
        item.put("previousStatus", AttributeValue.builder().s(previousStatus != null ? previousStatus : "").build());
        item.put("warnings", AttributeValue.builder().ss(warnings).build());
        item.put("createdAt", AttributeValue.builder().s(now.toString()).build());
        item.put("ttl", AttributeValue.builder().n(String.valueOf(now.plus(90, ChronoUnit.DAYS).getEpochSecond())).build());

        var request = PutItemRequest.builder()
                .tableName(complianceSnapshotsTable)
                .item(item)
                .build();
        dynamoDb.putItem(request);

        log.info("Created compliance snapshot {} with status {}", snapshotId, status);
        return snapshotId;
    }

    void updateSupplierCompliance(String tenantId, String supplierId, String status, double score) {
        var updateRequest = UpdateItemRequest.builder()
                .tableName(suppliersTable)
                .key(Map.of(
                        "tenantId", AttributeValue.builder().s(tenantId).build(),
                        "supplierId", AttributeValue.builder().s(supplierId).build()
                ))
                .updateExpression("SET complianceStatus = :s, complianceScore = :sc, complianceUpdatedAt = :ua")
                .expressionAttributeValues(Map.of(
                        ":s", AttributeValue.builder().s(status).build(),
                        ":sc", AttributeValue.builder().n(String.valueOf(score)).build(),
                        ":ua", AttributeValue.builder().s(Instant.now().toString()).build()
                ))
                .build();
        dynamoDb.updateItem(updateRequest);
        log.info("Updated supplier {} compliance to {} (score={})", supplierId, status, score);
    }

    void handleAutoBlock(String tenantId, String supplierId, String newStatus,
                          Map<String, AttributeValue> supplier) {
        if (!"NON_COMPLIANT".equals(newStatus)) return;

        var blockedSinceStr = getStringAttr(supplier, "blockedSince");
        var complianceUpdatedStr = getStringAttr(supplier, "complianceUpdatedAt");

        if (blockedSinceStr == null) {
            var updateRequest = UpdateItemRequest.builder()
                    .tableName(suppliersTable)
                    .key(Map.of(
                            "tenantId", AttributeValue.builder().s(tenantId).build(),
                            "supplierId", AttributeValue.builder().s(supplierId).build()
                    ))
                    .updateExpression("SET nonCompliantSince = :ncs")
                    .expressionAttributeValues(Map.of(
                            ":ncs", AttributeValue.builder().s(Instant.now().toString()).build()
                    ))
                    .build();
            dynamoDb.updateItem(updateRequest);
            return;
        }

        try {
            var nonCompliantSince = Instant.parse(blockedSinceStr);
            var daysNonCompliant = ChronoUnit.DAYS.between(nonCompliantSince, Instant.now());

            if (daysNonCompliant >= maxNonCompliantDays) {
                log.info("Auto-blocking supplier {} after {} days non-compliant", supplierId, daysNonCompliant);

                var updateRequest = UpdateItemRequest.builder()
                        .tableName(suppliersTable)
                        .key(Map.of(
                                "tenantId", AttributeValue.builder().s(tenantId).build(),
                                "supplierId", AttributeValue.builder().s(supplierId).build()
                        ))
                        .updateExpression("SET #s = :blk, blockedSince = :bs, blockedReason = :br")
                        .expressionAttributeNames(Map.of("#s", "status"))
                        .expressionAttributeValues(Map.of(
                                ":blk", AttributeValue.builder().s("BLOCKED").build(),
                                ":bs", AttributeValue.builder().s(Instant.now().toString()).build(),
                                ":br", AttributeValue.builder().s("Auto-blocked: NON_COMPLIANT for " + daysNonCompliant + " days").build()
                        ))
                        .build();
                dynamoDb.updateItem(updateRequest);

                var blockPayload = mapper.createObjectNode();
                blockPayload.put("tenantId", tenantId);
                blockPayload.put("supplierId", supplierId);
                blockPayload.put("reason", "Auto-blocked: NON_COMPLIANT for " + daysNonCompliant + " days");
                blockPayload.put("timestamp", Instant.now().toString());
                publishEvent("SupplierBlocked", blockPayload);
            }
        } catch (Exception e) {
            log.warn("Error in auto-block check: {}", e.getMessage());
        }
    }

    void publishComplianceRecalculated(String tenantId, String supplierId, double score,
                                        String status, String snapshotId) {
        var payload = mapper.createObjectNode();
        payload.put("tenantId", tenantId);
        payload.put("supplierId", supplierId);
        payload.put("score", score);
        payload.put("status", status);
        payload.put("snapshotId", snapshotId);
        payload.put("timestamp", Instant.now().toString());
        publishEvent("ComplianceRecalculated", payload);
    }

    void publishComplianceStatusChanged(String tenantId, String supplierId, String previousStatus,
                                         String newStatus, String snapshotId) {
        var payload = mapper.createObjectNode();
        payload.put("tenantId", tenantId);
        payload.put("supplierId", supplierId);
        payload.put("previousStatus", previousStatus);
        payload.put("newStatus", newStatus);
        payload.put("snapshotId", snapshotId);
        payload.put("timestamp", Instant.now().toString());
        publishEvent("ComplianceStatusChanged", payload);
    }

    void publishEvent(String eventType, ObjectNode payload) {
        var entry = PutEventsRequestEntry.builder()
                .eventBusName(eventBusName)
                .source("com.certiflow.compliance")
                .detailType("certiflow." + eventType)
                .detail(payload.toString())
                .time(Instant.now())
                .build();

        var request = PutEventsRequest.builder()
                .entries(entry)
                .build();
        eventBridge.putEvents(request);
        log.info("Published event: {}", eventType);
    }

    void sendNotification(String tenantId, String supplierId, String previousStatus, String newStatus) {
        if (notificationsQueueUrl == null || notificationsQueueUrl.isBlank()) return;

        try {
            var notification = mapper.createObjectNode();
            notification.put("type", "compliance-status-changed");
            notification.put("tenantId", tenantId);
            notification.put("supplierId", supplierId);
            notification.put("previousStatus", previousStatus);
            notification.put("newStatus", newStatus);

            var vars = mapper.createObjectNode();
            vars.put("supplierId", supplierId);
            vars.put("previousStatus", previousStatus != null ? previousStatus : "UNKNOWN");
            vars.put("newStatus", newStatus);
            notification.set("variables", vars);

            var msgRequest = SendMessageRequest.builder()
                    .queueUrl(notificationsQueueUrl)
                    .messageBody(notification.toString())
                    .messageDeduplicationId(UUID.randomUUID().toString())
                    .messageGroupId(tenantId + ":" + supplierId)
                    .build();
            sqs.sendMessage(msgRequest);
            log.info("Sent compliance notification to queue");
        } catch (Exception e) {
            log.warn("Failed to send notification: {}", e.getMessage());
        }
    }

    Map<String, Object> buildSuccessResult(Map<String, Object> input, String status,
                                            double score, String snapshotId) {
        var result = new HashMap<>(input);
        result.put("success", true);
        result.put("complianceStatus", status);
        result.put("complianceScore", score);
        result.put("snapshotId", snapshotId);
        return result;
    }

    Map<String, Object> errorResult(String message, Map<String, Object> input) {
        var result = new HashMap<>(input);
        result.put("success", false);
        result.put("errorMessage", message);
        log.warn("Error: {}", message);
        return result;
    }

    String stringVal(Map<String, Object> map, String key) {
        var val = map.get(key);
        return val != null ? val.toString() : null;
    }

    String getStringAttr(Map<String, AttributeValue> item, String key) {
        var attr = item.get(key);
        return attr != null ? attr.s() : null;
    }

    private static String envOrDefault(String key, String def) {
        var val = System.getenv(key);
        return val != null ? val : def;
    }
}
