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

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.*;

public class ExpirationScanHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(ExpirationScanHandler.class);

    private static final List<Long> EXPIRATION_WINDOWS = List.of(60L, 30L, 15L, 7L, 1L);

    private final DynamoDbClient dynamoDb;
    private final EventBridgeClient eventBridge;
    private final SqsClient sqs;
    private final ObjectMapper mapper;
    private final String documentsTable;
    private final String documentVersionsTable;
    private final String suppliersTable;
    private final String complianceSnapshotsTable;
    private final String notificationsQueueUrl;
    private final String eventBusName;
    private final int batchSize;
    private final ZoneId zone;

    public ExpirationScanHandler() {
        var config = LambdaConfig.load();
        this.dynamoDb = config.dynamoDbClient();
        this.eventBridge = config.eventBridgeClient();
        this.sqs = config.sqsClient();
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.documentsTable = envOrDefault("DOCUMENTS_TABLE", "certiflow-documents");
        this.documentVersionsTable = envOrDefault("DOCUMENT_VERSIONS_TABLE", "certiflow-document-versions");
        this.suppliersTable = envOrDefault("SUPPLIERS_TABLE", "certiflow-suppliers");
        this.complianceSnapshotsTable = envOrDefault("COMPLIANCE_SNAPSHOTS_TABLE", "certiflow-compliance-snapshots");
        this.notificationsQueueUrl = envOrDefault("NOTIFICATIONS_QUEUE_URL", "");
        this.eventBusName = envOrDefault("EVENT_BUS_NAME", "certiflow-events");
        this.batchSize = Integer.parseInt(envOrDefault("SCAN_BATCH_SIZE", "100"));
        this.zone = ZoneId.of("UTC");
    }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> input, Context context) {
        log.info("Starting expiration scan");

        try {
            var now = Instant.now();
            var today = ZonedDateTime.ofInstant(now, zone).toLocalDate();
            var affectedSuppliers = new HashSet<String>();
            var stats = new ExpirationStats();

            for (var days : EXPIRATION_WINDOWS) {
                var targetDate = today.plusDays(days);
                log.info("Scanning documents expiring in {} days (target date: {})", days, targetDate);
                var supplierIds = scanDocumentsExpiringOn(targetDate, days, now);
                affectedSuppliers.addAll(supplierIds);
                stats.addToWindow(days, supplierIds.size());
            }

            var pastDocs = scanDocumentsPastExpiration(now);
            affectedSuppliers.addAll(pastDocs);
            stats.expiredCount = pastDocs.size();

            for (var supplierId : affectedSuppliers) {
                try {
                    triggerComplianceRecalculation(supplierId);
                } catch (Exception e) {
                    log.warn("Failed to trigger compliance recalc for supplier {}: {}", supplierId, e.getMessage());
                }
            }

            stats.processedAt = now.toString();
            stats.affectedSuppliers = affectedSuppliers.size();

            var result = new HashMap<String, Object>();
            result.put("success", true);
            result.put("expiringSoon", stats.expiringSoonCount);
            result.put("expired", stats.expiredCount);
            result.put("affectedSuppliers", affectedSuppliers.size());
            result.put("processedAt", now.toString());

            log.info("Expiration scan complete: expiringSoon={}, expired={}, suppliers={}",
                    stats.expiringSoonCount, stats.expiredCount, affectedSuppliers.size());

            return result;
        } catch (Exception e) {
            log.error("Expiration scan failed: {}", e.getMessage(), e);
            var result = new HashMap<String, Object>();
            result.put("success", false);
            result.put("errorMessage", e.getMessage());
            return result;
        }
    }

    Set<String> scanDocumentsExpiringOn(java.time.LocalDate targetDate, long daysFromNow, Instant now) {
        var suppliersAffected = new HashSet<String>();
        var expirationDateStr = targetDate.toString();

        Map<String, AttributeValue> lastKey = null;
        int processed = 0;

        do {
            var builder = QueryRequest.builder()
                    .tableName(documentsTable)
                    .indexName("expiration-index")
                    .keyConditionExpression("expirationDate = :ed")
                    .expressionAttributeValues(Map.of(
                            ":ed", AttributeValue.builder().s(expirationDateStr).build()
                    ))
                    .limit(batchSize);

            if (lastKey != null) {
                builder = builder.exclusiveStartKey(lastKey);
            }

            var response = dynamoDb.query(builder.build());

            for (var item : response.items()) {
                try {
                    var documentId = getStringAttr(item, "documentId");
                    var tenantId = getStringAttr(item, "tenantId");
                    var supplierId = getStringAttr(item, "supplierId");
                    var currentStatus = getStringAttr(item, "status");

                    if (supplierId == null) continue;

                    if ("EXPIRED".equals(currentStatus) || "EXPIRING".equals(currentStatus)) {
                        continue;
                    }

                    var dedupKey = "expiring:" + documentId + ":" + daysFromNow + "d";
                    if (hasBeenNotified(dedupKey, tenantId, documentId)) {
                        log.debug("Already notified for document {} at {} days", documentId, daysFromNow);
                        continue;
                    }

                    updateDocumentStatus(tenantId, documentId, "EXPIRING", dedupKey);

                    suppliersAffected.add(supplierId);

                    publishDocumentExpiring(tenantId, documentId, supplierId, expirationDateStr, daysFromNow);
                    sendNotification("document-expiring", tenantId, supplierId, documentId,
                            Map.of("daysRemaining", String.valueOf(daysFromNow),
                                    "expirationDate", expirationDateStr));

                    processed++;
                } catch (Exception e) {
                    log.warn("Error processing expiring document: {}", e.getMessage());
                }
            }

            lastKey = response.lastEvaluatedKey();
        } while (lastKey != null && !lastKey.isEmpty());

        log.info("Processed {} documents expiring in {} days", processed, daysFromNow);
        return suppliersAffected;
    }

    Set<String> scanDocumentsPastExpiration(Instant now) {
        var suppliersAffected = new HashSet<String>();
        var today = ZonedDateTime.ofInstant(now, zone).toLocalDate();
        var yesterday = today.minusDays(1);
        var yesterdayStr = yesterday.toString();
        var todayStr = today.toString();

        Map<String, AttributeValue> lastKey = null;
        int processed = 0;

        var dateValues = new HashMap<String, AttributeValue>();
        dateValues.put(":yesterday", AttributeValue.builder().s(yesterdayStr).build());
        dateValues.put(":today", AttributeValue.builder().s(todayStr).build());

        do {
            var builder = ScanRequest.builder()
                    .tableName(documentsTable)
                    .filterExpression("expirationDate < :today AND expirationDate >= :yesterday AND #s <> :expired")
                    .expressionAttributeNames(Map.of("#s", "status"))
                    .expressionAttributeValues(Map.of(
                            ":today", AttributeValue.builder().s(todayStr).build(),
                            ":yesterday", AttributeValue.builder().s(yesterdayStr).build(),
                            ":expired", AttributeValue.builder().s("EXPIRED").build()
                    ))
                    .limit(batchSize);

            if (lastKey != null) {
                builder = builder.exclusiveStartKey(lastKey);
            }

            var response = dynamoDb.scan(builder.build());

            for (var item : response.items()) {
                try {
                    var documentId = getStringAttr(item, "documentId");
                    var tenantId = getStringAttr(item, "tenantId");
                    var supplierId = getStringAttr(item, "supplierId");
                    var expirationDate = getStringAttr(item, "expirationDate");

                    if (supplierId == null) continue;

                    var dedupKey = "expired:" + documentId + ":" + todayStr;
                    if (hasBeenNotified(dedupKey, tenantId, documentId)) {
                        continue;
                    }

                    updateDocumentStatus(tenantId, documentId, "EXPIRED", dedupKey);

                    suppliersAffected.add(supplierId);

                    publishDocumentExpired(tenantId, documentId, supplierId, expirationDate);
                    sendNotification("document-expired", tenantId, supplierId, documentId,
                            Map.of("expirationDate", expirationDate != null ? expirationDate : "unknown"));

                    processed++;
                } catch (Exception e) {
                    log.warn("Error processing expired document: {}", e.getMessage());
                }
            }

            lastKey = response.lastEvaluatedKey();
        } while (lastKey != null && !lastKey.isEmpty());

        log.info("Marked {} documents as expired", processed);
        return suppliersAffected;
    }

    boolean hasBeenNotified(String dedupKey, String tenantId, String documentId) {
        try {
            var request = GetItemRequest.builder()
                    .tableName(documentsTable)
                    .key(Map.of(
                            "tenantId", AttributeValue.builder().s(tenantId).build(),
                            "documentId", AttributeValue.builder().s(documentId).build()
                    ))
                    .projectionExpression("notificationKeys")
                    .build();
            var response = dynamoDb.getItem(request);
            if (response.hasItem()) {
                var keys = response.item().get("notificationKeys");
                if (keys != null && keys.ss() != null && keys.ss().contains(dedupKey)) {
                    return true;
                }
            }
            return false;
        } catch (Exception e) {
            log.warn("Dedup check failed for {}: {}", dedupKey, e.getMessage());
            return false;
        }
    }

    void updateDocumentStatus(String tenantId, String documentId, String status, String dedupKey) {
        try {
            var updateRequest = UpdateItemRequest.builder()
                    .tableName(documentsTable)
                    .key(Map.of(
                            "tenantId", AttributeValue.builder().s(tenantId).build(),
                            "documentId", AttributeValue.builder().s(documentId).build()
                    ))
                    .updateExpression("SET #s = :st, updatedAt = :ua ADD notificationKeys :nk")
                    .expressionAttributeNames(Map.of("#s", "status"))
                    .expressionAttributeValues(Map.of(
                            ":st", AttributeValue.builder().s(status).build(),
                            ":ua", AttributeValue.builder().s(Instant.now().toString()).build(),
                            ":nk", AttributeValue.builder().ss(dedupKey).build()
                    ))
                    .build();
            dynamoDb.updateItem(updateRequest);
            log.info("Updated document {} status to {}", documentId, status);
        } catch (Exception e) {
            log.warn("Failed to update document {} status: {}", documentId, e.getMessage());
        }
    }

    void publishDocumentExpiring(String tenantId, String documentId, String supplierId,
                                  String expirationDate, long daysRemaining) {
        var payload = mapper.createObjectNode();
        payload.put("tenantId", tenantId);
        payload.put("documentId", documentId);
        payload.put("supplierId", supplierId);
        payload.put("expirationDate", expirationDate);
        payload.put("daysRemaining", daysRemaining);
        payload.put("timestamp", Instant.now().toString());
        publishEvent("DocumentExpiring", payload);
    }

    void publishDocumentExpired(String tenantId, String documentId, String supplierId,
                                 String expirationDate) {
        var payload = mapper.createObjectNode();
        payload.put("tenantId", tenantId);
        payload.put("documentId", documentId);
        payload.put("supplierId", supplierId);
        payload.put("expirationDate", expirationDate != null ? expirationDate : "");
        payload.put("timestamp", Instant.now().toString());
        publishEvent("DocumentExpired", payload);
    }

    void publishEvent(String eventType, ObjectNode payload) {
        var entry = PutEventsRequestEntry.builder()
                .eventBusName(eventBusName)
                .source("com.certiflow.expiration-scan")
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

    void sendNotification(String type, String tenantId, String supplierId,
                           String documentId, Map<String, String> variables) {
        if (notificationsQueueUrl == null || notificationsQueueUrl.isBlank()) return;

        try {
            var notification = mapper.createObjectNode();
            notification.put("type", type);
            notification.put("tenantId", tenantId);
            notification.put("supplierId", supplierId);
            notification.put("documentId", documentId);

            var vars = mapper.createObjectNode();
            for (var entry : variables.entrySet()) {
                vars.put(entry.getKey(), entry.getValue());
            }
            vars.put("supplierId", supplierId);
            vars.put("documentId", documentId);
            notification.set("variables", vars);

            var msgRequest = SendMessageRequest.builder()
                    .queueUrl(notificationsQueueUrl)
                    .messageBody(notification.toString())
                    .messageDeduplicationId(UUID.randomUUID().toString())
                    .messageGroupId(tenantId + ":" + supplierId)
                    .build();
            sqs.sendMessage(msgRequest);
        } catch (Exception e) {
            log.warn("Failed to send notification: {}", e.getMessage());
        }
    }

    void triggerComplianceRecalculation(String supplierId) {
        var payload = mapper.createObjectNode();
        payload.put("supplierId", supplierId);
        payload.put("triggeredBy", "expiration-scan");
        payload.put("timestamp", Instant.now().toString());

        publishEvent("ComplianceRecalculationRequested", payload);
    }

    String getStringAttr(Map<String, AttributeValue> item, String key) {
        var attr = item.get(key);
        return attr != null ? attr.s() : null;
    }

    private static String envOrDefault(String key, String def) {
        var val = System.getenv(key);
        return val != null ? val : def;
    }

    static class ExpirationStats {
        int expiringSoonCount;
        int expiredCount;
        int affectedSuppliers;
        String processedAt;
        final Map<Long, Integer> windowCounts = new HashMap<>();

        void addToWindow(long days, int count) {
            windowCounts.put(days, count);
            expiringSoonCount += count;
        }
    }
}
