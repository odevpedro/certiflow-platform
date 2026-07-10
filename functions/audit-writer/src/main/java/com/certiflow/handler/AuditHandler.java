package com.certiflow.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.amazonaws.services.lambda.runtime.events.SQSEvent.SQSMessage;
import com.certiflow.config.LambdaConfig;
import com.certiflow.service.AuditEventFormatter;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.*;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

public class AuditHandler implements RequestHandler<SQSEvent, SQSBatchResponse> {

    private static final Logger log = LoggerFactory.getLogger(AuditHandler.class);

    private final DynamoDbClient dynamoDb;
    private final S3Client s3;
    private final SqsClient sqs;
    private final ObjectMapper mapper;
    private final AuditEventFormatter formatter;
    private final String auditEventsTable;
    private final String auditBucket;
    private final String dlqUrl;

    public AuditHandler() {
        var config = LambdaConfig.load();
        this.dynamoDb = config.dynamoDbClient();
        this.s3 = config.s3Client();
        this.sqs = config.sqsClient();
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.formatter = new AuditEventFormatter();
        this.auditEventsTable = envOrDefault("AUDIT_EVENTS_TABLE", "certiflow-audit-events");
        this.auditBucket = envOrDefault("AUDIT_BUCKET", "certiflow-audit-logs");
        this.dlqUrl = envOrDefault("DLQ_URL", "");
    }

    @Override
    public SQSBatchResponse handleRequest(SQSEvent event, Context context) {
        log.info("Processing {} audit messages", event.getRecords().size());

        var batchResponse = new SQSBatchResponse();
        var failedMessageIds = new ArrayList<SQSBatchResponse.BatchItemFailure>();

        for (var record : event.getRecords()) {
            try {
                processRecord(record);
            } catch (Exception e) {
                log.error("Failed to process audit message {}: {}", record.getMessageId(), e.getMessage(), e);
                sendToDlq(record);
                failedMessageIds.add(new SQSBatchResponse.BatchItemFailure(record.getMessageId()));
            }
        }

        batchResponse.setBatchItemFailures(failedMessageIds);
        log.info("Processed {} audit messages, {} failures",
                event.getRecords().size(), failedMessageIds.size());

        return batchResponse;
    }

    void processRecord(SQSMessage record) {
        var body = record.getBody();
        log.debug("Processing audit event: {}", body);

        JsonNode eventEnvelope;
        try {
            eventEnvelope = mapper.readTree(body);
        } catch (Exception e) {
            log.error("Invalid audit event JSON, sending to DLQ: {}", e.getMessage());
            throw new RuntimeException("Invalid JSON: " + e.getMessage());
        }

        var eventId = getNodeText(eventEnvelope, "eventId", UUID.randomUUID().toString());
        var tenantId = getNodeText(eventEnvelope, "tenantId", "unknown");
        var eventType = getNodeText(eventEnvelope, "eventType", "unknown");
        var timestamp = Instant.now();

        if (isDuplicate(eventId)) {
            log.info("Duplicate audit event {}, skipping", eventId);
            return;
        }

        var enrichedEvent = formatter.enrichEvent(eventEnvelope, timestamp);

        try {
            writeToDynamoDb(eventId, tenantId, eventType, enrichedEvent, timestamp);
        } catch (Exception e) {
            log.error("DynamoDB write failed for event {}, sending to DLQ: {}", eventId, e.getMessage());
            sendToDlq(record);
            throw new RuntimeException("DynamoDB write failed: " + e.getMessage());
        }

        try {
            writeToS3(tenantId, eventId, enrichedEvent, timestamp);
        } catch (Exception e) {
            log.warn("S3 write failed for event {}: {}", eventId, e.getMessage());
        }
    }

    void writeToDynamoDb(String eventId, String tenantId, String eventType,
                          JsonNode enrichedEvent, Instant timestamp) {
        var item = new HashMap<String, AttributeValue>();
        item.put("eventId", AttributeValue.builder().s(eventId).build());
        item.put("tenantId", AttributeValue.builder().s(tenantId).build());
        item.put("eventType", AttributeValue.builder().s(eventType).build());
        item.put("createdAt", AttributeValue.builder().s(timestamp.toString()).build());
        item.put("payload", AttributeValue.builder().s(enrichedEvent.toString()).build());
        item.put("ttl", AttributeValue.builder().n(
                String.valueOf(timestamp.getEpochSecond() + 90 * 86400)).build());

        var request = PutItemRequest.builder()
                .tableName(auditEventsTable)
                .item(item)
                .conditionExpression("attribute_not_exists(eventId)")
                .build();

        try {
            dynamoDb.putItem(request);
            log.info("Wrote audit event {} to DynamoDB", eventId);
        } catch (ConditionalCheckFailedException e) {
            log.info("Audit event {} already exists in DynamoDB", eventId);
        }
    }

    void writeToS3(String tenantId, String eventId, JsonNode enrichedEvent, Instant timestamp) {
        var jsonLine = formatter.toJsonLine(enrichedEvent);
        var s3Key = formatter.buildS3Key(tenantId, timestamp, eventId);

        var request = PutObjectRequest.builder()
                .bucket(auditBucket)
                .key(s3Key)
                .contentType("application/jsonl")
                .build();

        s3.putObject(request, RequestBody.fromString(jsonLine, StandardCharsets.UTF_8));

        log.info("Wrote audit event to S3: s3://{}/{}", auditBucket, s3Key);
    }

    boolean isDuplicate(String eventId) {
        try {
            var request = GetItemRequest.builder()
                    .tableName(auditEventsTable)
                    .key(Map.of(
                            "eventId", AttributeValue.builder().s(eventId).build()
                    ))
                    .projectionExpression("eventId")
                    .consistentRead(true)
                    .build();
            var response = dynamoDb.getItem(request);
            return response.hasItem();
        } catch (Exception e) {
            log.warn("Idempotency check failed for event {}: {}", eventId, e.getMessage());
            return false;
        }
    }

    void sendToDlq(SQSMessage record) {
        if (dlqUrl == null || dlqUrl.isBlank()) {
            log.warn("No DLQ configured, dropping failed message {}", record.getMessageId());
            return;
        }

        try {
            var request = SendMessageRequest.builder()
                    .queueUrl(dlqUrl)
                    .messageBody(record.getBody())
                    .messageAttributes(record.getMessageAttributes())
                    .build();
            sqs.sendMessage(request);
            log.info("Sent failed message {} to DLQ", record.getMessageId());
        } catch (Exception e) {
            log.error("Failed to send message to DLQ: {}", e.getMessage(), e);
        }
    }

    String getNodeText(JsonNode node, String field, String def) {
        var val = node.get(field);
        return val != null ? val.asText() : def;
    }

    private static String envOrDefault(String key, String def) {
        var val = System.getenv(key);
        return val != null ? val : def;
    }

    public static class SQSBatchResponse {
        private List<BatchItemFailure> batchItemFailures = new ArrayList<>();

        public List<BatchItemFailure> getBatchItemFailures() {
            return batchItemFailures;
        }

        public void setBatchItemFailures(List<BatchItemFailure> batchItemFailures) {
            this.batchItemFailures = batchItemFailures;
        }

        public static class BatchItemFailure {
            private String itemIdentifier;

            public BatchItemFailure() {}

            public BatchItemFailure(String itemIdentifier) {
                this.itemIdentifier = itemIdentifier;
            }

            public String getItemIdentifier() {
                return itemIdentifier;
            }

            public void setItemIdentifier(String itemIdentifier) {
                this.itemIdentifier = itemIdentifier;
            }
        }
    }
}
