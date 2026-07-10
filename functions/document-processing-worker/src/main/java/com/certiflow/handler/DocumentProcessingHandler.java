package com.certiflow.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.certiflow.config.LambdaConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadObjectResponse;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.io.*;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;

public class DocumentProcessingHandler implements RequestHandler<Map<String, Object>, Map<String, Object>> {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessingHandler.class);

    private final DynamoDbClient dynamoDb;
    private final S3Client s3;
    private final SqsClient sqs;
    private final EventBridgeClient eventBridge;
    private final ObjectMapper mapper;
    private final String documentsTable;
    private final String documentVersionsTable;
    private final String reviewTasksTable;
    private final String requirementsTable;
    private final String eventBusName;
    private final String processedQueueUrl;

    public DocumentProcessingHandler() {
        var config = LambdaConfig.load();
        this.dynamoDb = config.dynamoDbClient();
        this.s3 = config.s3Client();
        this.sqs = config.sqsClient();
        this.eventBridge = config.eventBridgeClient();
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.documentsTable = envOrDefault("DOCUMENTS_TABLE", "certiflow-documents");
        this.documentVersionsTable = envOrDefault("DOCUMENT_VERSIONS_TABLE", "certiflow-document-versions");
        this.reviewTasksTable = envOrDefault("REVIEW_TASKS_TABLE", "certiflow-review-tasks");
        this.requirementsTable = envOrDefault("REQUIREMENTS_TABLE", "certiflow-requirements");
        this.eventBusName = envOrDefault("EVENT_BUS_NAME", "certiflow-events");
        this.processedQueueUrl = envOrDefault("PROCESSED_QUEUE_URL", "");
    }

    @Override
    public Map<String, Object> handleRequest(Map<String, Object> input, Context context) {
        var step = (String) input.getOrDefault("step", "");
        log.info("Processing step: {}", step);

        try {
            return switch (step) {
                case "validate" -> handleValidate(input);
                case "read-metadata" -> handleReadMetadata(input);
                case "checksum" -> handleChecksum(input);
                case "validate-requirement" -> handleValidateRequirement(input);
                case "register-version" -> handleRegisterVersion(input);
                case "create-review" -> handleCreateReview(input);
                case "publish-processed" -> handlePublishProcessed(input);
                case "publish-failed" -> handlePublishFailed(input);
                default -> {
                    log.warn("Unknown step: {}", step);
                    yield errorResult("Unknown step: " + step, input);
                }
            };
        } catch (Exception e) {
            log.error("Step {} failed: {}", step, e.getMessage(), e);
            return errorResult(e.getMessage(), input);
        }
    }

    Map<String, Object> handleValidate(Map<String, Object> input) {
        log.info("Step: validate");

        var detail = getNested(input, "detail");
        if (detail == null) {
            return errorResult("Missing detail in input", input);
        }

        var bucket = stringVal(detail, "bucket");
        var key = stringVal(detail, "key");
        var size = longVal(detail, "size", 0L);
        var contentType = stringVal(detail, "contentType");

        if (bucket == null || bucket.isBlank()) {
            return errorResult("Missing bucket", input);
        }
        if (key == null || key.isBlank()) {
            return errorResult("Missing key", input);
        }

        var decodedKey = URLDecoder.decode(key.replace("+", " "), StandardCharsets.UTF_8);
        if (size <= 0) {
            return errorResult("Invalid file size: " + size, input);
        }
        if (contentType == null || contentType.isBlank()) {
            return errorResult("Missing content type", input);
        }

        var result = new HashMap<>(input);
        result.put("bucket", bucket);
        result.put("key", decodedKey);
        result.put("size", size);
        result.put("contentType", contentType);
        result.put("validationResult", "PASSED");
        return result;
    }

    Map<String, Object> handleReadMetadata(Map<String, Object> input) {
        log.info("Step: read-metadata");

        var bucket = stringVal(input, "bucket");
        var key = stringVal(input, "key");

        if (bucket == null || key == null) {
            return errorResult("Missing bucket or key", input);
        }

        try {
            var headRequest = HeadObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();
            HeadObjectResponse headResponse = s3.headObject(headRequest);

            var tenantId = headResponse.metadata().getOrDefault("tenantid",
                    headResponse.metadata().getOrDefault("tenantId", ""));
            var supplierId = headResponse.metadata().getOrDefault("supplierid",
                    headResponse.metadata().getOrDefault("supplierId", ""));
            var documentId = headResponse.metadata().getOrDefault("documentid",
                    headResponse.metadata().getOrDefault("documentId", ""));
            var documentType = headResponse.metadata().getOrDefault("documenttype",
                    headResponse.metadata().getOrDefault("documentType", ""));

            if (tenantId.isBlank()) {
                return errorResult("Missing tenantId metadata", input);
            }
            if (supplierId.isBlank()) {
                return errorResult("Missing supplierId metadata", input);
            }

            var result = new HashMap<>(input);
            result.put("tenantId", tenantId);
            result.put("supplierId", supplierId);
            result.put("documentId", documentId.isBlank() ? UUID.randomUUID().toString() : documentId);
            result.put("documentType", documentType);
            result.put("s3etag", headResponse.eTag());
            result.put("contentLength", headResponse.contentLength());
            return result;
        } catch (Exception e) {
            log.error("Failed to read S3 metadata: {}", e.getMessage(), e);
            return errorResult("Failed to read S3 metadata: " + e.getMessage(), input);
        }
    }

    Map<String, Object> handleChecksum(Map<String, Object> input) {
        log.info("Step: checksum");

        var bucket = stringVal(input, "bucket");
        var key = stringVal(input, "key");

        if (bucket == null || key == null) {
            return errorResult("Missing bucket or key", input);
        }

        try {
            var getRequest = GetObjectRequest.builder()
                    .bucket(bucket)
                    .key(key)
                    .build();
            ResponseInputStream<?> s3Stream = s3.getObject(getRequest);
            var digest = MessageDigest.getInstance("SHA-256");
            var buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = s3Stream.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
            s3Stream.close();

            var checksum = bytesToHex(digest.digest());
            log.info("Calculated SHA-256: {}", checksum);

            var result = new HashMap<>(input);
            result.put("checksum", checksum);
            result.put("checksumAlgorithm", "SHA-256");
            return result;
        } catch (NoSuchAlgorithmException | IOException e) {
            log.error("Failed to calculate checksum: {}", e.getMessage(), e);
            return errorResult("Checksum calculation failed: " + e.getMessage(), input);
        }
    }

    Map<String, Object> handleValidateRequirement(Map<String, Object> input) {
        log.info("Step: validate-requirement");

        var tenantId = stringVal(input, "tenantId");
        var documentType = stringVal(input, "documentType");
        var supplierId = stringVal(input, "supplierId");

        if (tenantId == null || documentType == null) {
            return errorResult("Missing tenantId or documentType", input);
        }

        try {
            var queryRequest = QueryRequest.builder()
                    .tableName(requirementsTable)
                    .indexName("tenant-document-type-index")
                    .keyConditionExpression("tenantId = :tid AND documentType = :dt")
                    .expressionAttributeValues(Map.of(
                            ":tid", AttributeValue.builder().s(tenantId).build(),
                            ":dt", AttributeValue.builder().s(documentType).build()
                    ))
                    .build();

            var queryResponse = dynamoDb.query(queryRequest);

            if (queryResponse.count() == 0) {
                log.warn("No requirement found for tenant {} type {}", tenantId, documentType);
                var result = new HashMap<>(input);
                result.put("requirementValidated", false);
                result.put("requirementMessage", "No matching requirement found");
                return result;
            }

            var requirement = queryResponse.items().get(0);
            var isRequired = "REQUIRED".equals(getStringAttr(requirement, "requirementType"));
            var maxSize = getLongAttr(requirement, "maxSizeBytes", 0L);
            var allowedTypes = getStringSetAttr(requirement, "allowedContentTypes");

            var fileSize = longVal(input, "size", 0L);
            var contentType = stringVal(input, "contentType");

            var issues = new ArrayList<String>();

            if (maxSize > 0 && fileSize > maxSize) {
                issues.add("File size " + fileSize + " exceeds max " + maxSize);
            }
            if (allowedTypes != null && !allowedTypes.isEmpty() && contentType != null) {
                if (!allowedTypes.contains(contentType)) {
                    issues.add("Content type " + contentType + " not in allowed types: " + allowedTypes);
                }
            }

            var requirementValidated = !isRequired || issues.isEmpty();
            var result = new HashMap<>(input);
            result.put("requirementValidated", requirementValidated);
            result.put("isRequired", isRequired);
            result.put("requirementIssues", issues);
            result.put("requirementMessage", issues.isEmpty() ? "VALID" : String.join("; ", issues));

            return result;
        } catch (Exception e) {
            log.error("Requirement validation failed: {}", e.getMessage(), e);
            return errorResult("Requirement validation failed: " + e.getMessage(), input);
        }
    }

    Map<String, Object> handleRegisterVersion(Map<String, Object> input) {
        log.info("Step: register-version");

        var documentId = stringVal(input, "documentId");
        var tenantId = stringVal(input, "tenantId");
        var supplierId = stringVal(input, "supplierId");
        var bucket = stringVal(input, "bucket");
        var key = stringVal(input, "key");
        var checksum = stringVal(input, "checksum");
        var contentLength = longVal(input, "contentLength", 0L);
        var contentType = stringVal(input, "contentType");

        if (documentId == null || tenantId == null || supplierId == null) {
            return errorResult("Missing documentId, tenantId, or supplierId", input);
        }

        var now = Instant.now();
        var versionId = UUID.randomUUID().toString();
        var versionNumber = 1L;

        try {
            var existingDoc = getItem(documentsTable, Map.of(
                    "tenantId", AttributeValue.builder().s(tenantId).build(),
                    "documentId", AttributeValue.builder().s(documentId).build()
            ));

            if (existingDoc != null) {
                versionNumber = getLongAttr(existingDoc, "currentVersion", 0L) + 1;
            }

            var s3Key = tenantId + "/" + supplierId + "/" + documentId + "/" + versionId + "/" + key;

            var versionItem = new HashMap<String, AttributeValue>();
            versionItem.put("tenantId", AttributeValue.builder().s(tenantId).build());
            versionItem.put("versionId", AttributeValue.builder().s(versionId).build());
            versionItem.put("documentId", AttributeValue.builder().s(documentId).build());
            versionItem.put("supplierId", AttributeValue.builder().s(supplierId).build());
            versionItem.put("versionNumber", AttributeValue.builder().n(String.valueOf(versionNumber)).build());
            versionItem.put("bucket", AttributeValue.builder().s(bucket).build());
            versionItem.put("s3Key", AttributeValue.builder().s(s3Key).build());
            versionItem.put("originalKey", AttributeValue.builder().s(key).build());
            versionItem.put("checksum", AttributeValue.builder().s(checksum != null ? checksum : "").build());
            versionItem.put("fileSize", AttributeValue.builder().n(String.valueOf(contentLength)).build());
            versionItem.put("contentType", AttributeValue.builder().s(contentType != null ? contentType : "").build());
            versionItem.put("status", AttributeValue.builder().s("PENDING_REVIEW").build());
            versionItem.put("createdAt", AttributeValue.builder().s(now.toString()).build());
            versionItem.put("createdBy", AttributeValue.builder().s("system").build());

            var putRequest = PutItemRequest.builder()
                    .tableName(documentVersionsTable)
                    .item(versionItem)
                    .build();
            dynamoDb.putItem(putRequest);

            if (existingDoc == null) {
                var docItem = new HashMap<String, AttributeValue>();
                docItem.put("tenantId", AttributeValue.builder().s(tenantId).build());
                docItem.put("documentId", AttributeValue.builder().s(documentId).build());
                docItem.put("supplierId", AttributeValue.builder().s(supplierId).build());
                docItem.put("currentVersion", AttributeValue.builder().n(String.valueOf(versionNumber)).build());
                docItem.put("latestVersionId", AttributeValue.builder().s(versionId).build());
                docItem.put("status", AttributeValue.builder().s("PENDING_REVIEW").build());
                docItem.put("createdAt", AttributeValue.builder().s(now.toString()).build());

                var putDocRequest = PutItemRequest.builder()
                        .tableName(documentsTable)
                        .item(docItem)
                        .conditionExpression("attribute_not_exists(documentId)")
                        .build();
                try {
                    dynamoDb.putItem(putDocRequest);
                } catch (ConditionalCheckFailedException e) {
                    var updateRequest = UpdateItemRequest.builder()
                            .tableName(documentsTable)
                            .key(Map.of(
                                    "tenantId", AttributeValue.builder().s(tenantId).build(),
                                    "documentId", AttributeValue.builder().s(documentId).build()
                            ))
                            .updateExpression("SET currentVersion = :v, latestVersionId = :vid, #s = :s")
                            .expressionAttributeNames(Map.of("#s", "status"))
                            .expressionAttributeValues(Map.of(
                                    ":v", AttributeValue.builder().n(String.valueOf(versionNumber)).build(),
                                    ":vid", AttributeValue.builder().s(versionId).build(),
                                    ":s", AttributeValue.builder().s("PENDING_REVIEW").build()
                            ))
                            .build();
                    dynamoDb.updateItem(updateRequest);
                }
            } else {
                var updateRequest = UpdateItemRequest.builder()
                        .tableName(documentsTable)
                        .key(Map.of(
                                "tenantId", AttributeValue.builder().s(tenantId).build(),
                                "documentId", AttributeValue.builder().s(documentId).build()
                        ))
                        .updateExpression("SET currentVersion = :v, latestVersionId = :vid, #s = :s")
                        .expressionAttributeNames(Map.of("#s", "status"))
                        .expressionAttributeValues(Map.of(
                                ":v", AttributeValue.builder().n(String.valueOf(versionNumber)).build(),
                                ":vid", AttributeValue.builder().s(versionId).build(),
                                ":s", AttributeValue.builder().s("PENDING_REVIEW").build()
                        ))
                        .build();
                dynamoDb.updateItem(updateRequest);
            }

            log.info("Registered version {} for document {}", versionId, documentId);

            var result = new HashMap<>(input);
            result.put("versionId", versionId);
            result.put("versionNumber", versionNumber);
            result.put("s3Key", s3Key);
            return result;
        } catch (Exception e) {
            log.error("Failed to register version: {}", e.getMessage(), e);
            return errorResult("Version registration failed: " + e.getMessage(), input);
        }
    }

    Map<String, Object> handleCreateReview(Map<String, Object> input) {
        log.info("Step: create-review");

        var tenantId = stringVal(input, "tenantId");
        var documentId = stringVal(input, "documentId");
        var versionId = stringVal(input, "versionId");
        var supplierId = stringVal(input, "supplierId");

        if (tenantId == null || documentId == null) {
            return errorResult("Missing tenantId or documentId", input);
        }

        try {
            var reviewId = UUID.randomUUID().toString();
            var now = Instant.now();

            var reviewItem = new HashMap<String, AttributeValue>();
            reviewItem.put("tenantId", AttributeValue.builder().s(tenantId).build());
            reviewItem.put("taskId", AttributeValue.builder().s(reviewId).build());
            reviewItem.put("documentId", AttributeValue.builder().s(documentId).build());
            reviewItem.put("versionId", AttributeValue.builder().s(versionId != null ? versionId : "").build());
            reviewItem.put("supplierId", AttributeValue.builder().s(supplierId != null ? supplierId : "").build());
            reviewItem.put("status", AttributeValue.builder().s("OPEN").build());
            reviewItem.put("createdAt", AttributeValue.builder().s(now.toString()).build());
            reviewItem.put("updatedAt", AttributeValue.builder().s(now.toString()).build());
            reviewItem.put("assignedTo", AttributeValue.builder().s("").build());

            var putRequest = PutItemRequest.builder()
                    .tableName(reviewTasksTable)
                    .item(reviewItem)
                    .build();
            dynamoDb.putItem(putRequest);

            log.info("Created review task {} for document {}", reviewId, documentId);

            var result = new HashMap<>(input);
            result.put("reviewTaskId", reviewId);
            result.put("reviewStatus", "OPEN");
            return result;
        } catch (Exception e) {
            log.error("Failed to create review: {}", e.getMessage(), e);
            return errorResult("Review creation failed: " + e.getMessage(), input);
        }
    }

    Map<String, Object> handlePublishProcessed(Map<String, Object> input) {
        log.info("Step: publish-processed");

        var tenantId = stringVal(input, "tenantId");
        var documentId = stringVal(input, "documentId");
        var versionId = stringVal(input, "versionId");
        var supplierId = stringVal(input, "supplierId");
        var checksum = stringVal(input, "checksum");
        var reviewTaskId = stringVal(input, "reviewTaskId");

        try {
            var payload = mapper.createObjectNode();
            payload.put("tenantId", tenantId);
            payload.put("documentId", documentId);
            payload.put("versionId", versionId);
            payload.put("supplierId", supplierId);
            payload.put("checksum", checksum);
            payload.put("reviewTaskId", reviewTaskId);
            payload.put("timestamp", Instant.now().toString());
            payload.put("status", "PENDING_REVIEW");

            publishEvent("DocumentProcessed", payload);
            sendToQueue(payload);

            var result = new HashMap<>(input);
            result.put("eventPublished", true);
            result.put("eventType", "DocumentProcessed");
            return result;
        } catch (Exception e) {
            log.error("Failed to publish processed event: {}", e.getMessage(), e);
            return errorResult("Publish failed: " + e.getMessage(), input);
        }
    }

    Map<String, Object> handlePublishFailed(Map<String, Object> input) {
        log.info("Step: publish-failed");

        var errorMsg = stringVal(input, "errorMessage");
        if (errorMsg == null) {
            errorMsg = stringVal(input, "error");
        }

        try {
            var payload = mapper.createObjectNode();
            payload.put("tenantId", stringVal(input, "tenantId"));
            payload.put("documentId", stringVal(input, "documentId"));
            payload.put("supplierId", stringVal(input, "supplierId"));
            payload.put("bucket", stringVal(input, "bucket"));
            payload.put("key", stringVal(input, "key"));
            payload.put("errorMessage", errorMsg != null ? errorMsg : "Unknown error");
            payload.put("timestamp", Instant.now().toString());

            publishEvent("DocumentProcessingFailed", payload);
            sendToQueue(payload);

            var result = new HashMap<>(input);
            result.put("eventPublished", true);
            result.put("eventType", "DocumentProcessingFailed");
            result.put("processingResult", "FAILED");
            return result;
        } catch (Exception e) {
            log.error("Failed to publish failure event: {}", e.getMessage(), e);
            return errorResult("Publish failed: " + e.getMessage(), input);
        }
    }

    void publishEvent(String eventType, JsonNode payload) {
        var entry = PutEventsRequestEntry.builder()
                .eventBusName(eventBusName)
                .source("com.certiflow.document-processing")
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

    void sendToQueue(JsonNode payload) {
        if (processedQueueUrl == null || processedQueueUrl.isBlank()) {
            return;
        }
        try {
            var request = SendMessageRequest.builder()
                    .queueUrl(processedQueueUrl)
                    .messageBody(payload.toString())
                    .messageGroupId(payload.has("documentId") ? payload.get("documentId").asText() : "default")
                    .messageDeduplicationId(UUID.randomUUID().toString())
                    .build();
            sqs.sendMessage(request);
            log.info("Sent message to queue: {}", processedQueueUrl);
        } catch (Exception e) {
            log.error("Failed to send message to queue: {}", e.getMessage(), e);
        }
    }

    Map<String, Object> getNested(Map<String, Object> map, String key) {
        var val = map.get(key);
        if (val instanceof Map) {
            @SuppressWarnings("unchecked")
            var nested = (Map<String, Object>) val;
            return nested;
        }
        return null;
    }

    String stringVal(Map<String, Object> map, String key) {
        var val = map.get(key);
        return val != null ? val.toString() : null;
    }

    long longVal(Map<String, Object> map, String key, long def) {
        var val = map.get(key);
        if (val instanceof Number n) return n.longValue();
        if (val instanceof String s) {
            try { return Long.parseLong(s); } catch (NumberFormatException e) { return def; }
        }
        return def;
    }

    Map<String, AttributeValue> getItem(String table, Map<String, AttributeValue> key) {
        var request = GetItemRequest.builder()
                .tableName(table)
                .key(key)
                .build();
        var response = dynamoDb.getItem(request);
        return response.hasItem() ? response.item() : null;
    }

    String getStringAttr(Map<String, AttributeValue> item, String key) {
        var attr = item.get(key);
        return attr != null ? attr.s() : null;
    }

    long getLongAttr(Map<String, AttributeValue> item, String key, long def) {
        var attr = item.get(key);
        if (attr != null && attr.n() != null) {
            try { return Long.parseLong(attr.n()); } catch (NumberFormatException e) { return def; }
        }
        return def;
    }

    Set<String> getStringSetAttr(Map<String, AttributeValue> item, String key) {
        var attr = item.get(key);
        if (attr != null && attr.ss() != null) {
            return new HashSet<>(attr.ss());
        }
        return null;
    }

    Map<String, Object> errorResult(String message, Map<String, Object> input) {
        var result = new HashMap<>(input);
        result.put("errorMessage", message);
        result.put("success", false);
        result.put("processingResult", "FAILED");
        log.warn("Error result: {}", message);
        return result;
    }

    private static String bytesToHex(byte[] bytes) {
        var hex = new StringBuilder(bytes.length * 2);
        for (byte b : bytes) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private static String envOrDefault(String key, String def) {
        var val = System.getenv(key);
        return val != null ? val : def;
    }
}
