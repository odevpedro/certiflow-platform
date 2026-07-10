package com.certiflow.handler;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.SQSEvent;
import com.certiflow.config.LambdaConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.eventbridge.model.PutEventsResponse;
import software.amazon.awssdk.services.eventbridge.model.PutEventsResultEntry;

import java.time.Instant;
import java.util.*;

public class EventPublisherHandler implements RequestHandler<SQSEvent, Void> {

    private static final Logger log = LoggerFactory.getLogger(EventPublisherHandler.class);

    private final DynamoDbClient dynamoDb;
    private final EventBridgeClient eventBridge;
    private final ObjectMapper mapper;
    private final String outboxTable;
    private final String eventBusName;

    public EventPublisherHandler() {
        var config = LambdaConfig.load();
        this.dynamoDb = config.dynamoDbClient();
        this.eventBridge = config.eventBridgeClient();
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.outboxTable = envOrDefault("OUTBOX_TABLE", "certiflow-outbox");
        this.eventBusName = envOrDefault("EVENT_BUS_NAME", "certiflow-events");
    }

    public EventPublisherHandler(DynamoDbClient dynamoDb, EventBridgeClient eventBridge) {
        this.dynamoDb = dynamoDb;
        this.eventBridge = eventBridge;
        this.mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        this.outboxTable = envOrDefault("OUTBOX_TABLE", "certiflow-outbox");
        this.eventBusName = envOrDefault("EVENT_BUS_NAME", "certiflow-events");
    }

    @Override
    public Void handleRequest(SQSEvent event, Context context) {
        log.info("Processing {} SQS messages", event.getRecords().size());

        for (var record : event.getRecords()) {
            try {
                var body = record.getBody();
                log.info("Processing outbox event: {}", body);
                processOutboxMessage(body);
            } catch (Exception e) {
                log.error("Failed to process outbox event: {}", record.getMessageId(), e);
            }
        }

        return null;
    }

    void processOutboxMessage(String body) {
        try {
            var node = mapper.readTree(body);
            var eventId = node.has("eventId") ? node.get("eventId").asText() : UUID.randomUUID().toString();
            var tenantId = node.has("tenantId") ? node.get("tenantId").asText() : null;
            var eventType = node.has("eventType") ? node.get("eventType").asText() : "unknown";
            var payload = node.has("payload") ? node.get("payload").toString() : "{}";

            if (isAlreadyPublished(eventId)) {
                log.info("Event {} already published, skipping", eventId);
                return;
            }

            TenantContext.setTenantId(tenantId);

            var detailType = "certiflow." + eventType;
            var entry = PutEventsRequestEntry.builder()
                    .eventBusName(eventBusName)
                    .source("com.certiflow.event-publisher")
                    .detailType(detailType)
                    .detail(payload)
                    .resources()
                    .time(Instant.now())
                    .build();

            if (tenantId != null) {
                entry = entry.toBuilder()
                        .detail(payload)
                        .resources(List.of())
                        .build();
            }

            var putRequest = PutEventsRequest.builder()
                    .entries(entry)
                    .build();

            PutEventsResponse putResponse = eventBridge.putEvents(putRequest);

            var failedCount = putResponse.failedEntryCount();
            if (failedCount != null && failedCount > 0) {
                for (PutEventsResultEntry resultEntry : putResponse.entries()) {
                    if (resultEntry.errorCode() != null) {
                        log.error("Failed to publish event {}: {} - {}", eventId,
                                resultEntry.errorCode(), resultEntry.errorMessage());
                    }
                }
                updateEventStatus(eventId, "FAILED", null, tenantId);
            } else {
                log.info("Successfully published event {} to EventBridge", eventId);
                updateEventStatus(eventId, "PUBLISHED", null, tenantId);
            }

        } catch (Exception e) {
            log.error("Error processing outbox message: {}", e.getMessage(), e);
            var eventId = extractEventId(body);
            updateEventStatus(eventId, "FAILED", e.getMessage(), null);
        } finally {
            TenantContext.clear();
        }
    }

    boolean isAlreadyPublished(String eventId) {
        try {
            var key = Map.of("eventId", AttributeValue.builder().s(eventId).build());
            var request = GetItemRequest.builder()
                    .tableName(outboxTable)
                    .key(key)
                    .projectionExpression("eventStatus")
                    .build();
            GetItemResponse response = dynamoDb.getItem(request);
            if (response.hasItem()) {
                var status = response.item().get("eventStatus");
                return status != null && "PUBLISHED".equals(status.s());
            }
            return false;
        } catch (Exception e) {
            log.warn("Idempotency check failed for event {}: {}", eventId, e.getMessage());
            return false;
        }
    }

    void updateEventStatus(String eventId, String status, String errorMessage, String tenantId) {
        try {
            var keyBuilder = Map.<String, AttributeValue>of(
                    "eventId", AttributeValue.builder().s(eventId).build()
            );

            var updates = new ArrayList<String>();
            var values = new HashMap<String, AttributeValue>();
            var names = new HashMap<String, String>();

            updates.add("#s = :s");
            names.put("#s", "eventStatus");
            values.put(":s", AttributeValue.builder().s(status).build());

            updates.add("#at = :at");
            names.put("#at", "attempts");
            var attemptsVal = AttributeValue.builder().n("1").build();
            values.put(":at", attemptsVal);

            if (tenantId != null) {
                updates.add("#ti = :ti");
                names.put("#ti", "tenantId");
                values.put(":ti", AttributeValue.builder().s(tenantId).build());
            }

            if (errorMessage != null) {
                updates.add("#em = :em");
                names.put("#em", "errorMessage");
                values.put(":em", AttributeValue.builder().s(errorMessage).build());
            }

            var updateExpr = "SET " + String.join(", ", updates);

            var request = UpdateItemRequest.builder()
                    .tableName(outboxTable)
                    .key(keyBuilder)
                    .updateExpression(updateExpr)
                    .expressionAttributeNames(names)
                    .expressionAttributeValues(values)
                    .build();

            dynamoDb.updateItem(request);
            log.info("Updated event {} status to {}", eventId, status);
        } catch (Exception e) {
            log.error("Failed to update event {} status: {}", eventId, e.getMessage(), e);
        }
    }

    String extractEventId(String body) {
        try {
            var node = mapper.readTree(body);
            return node.has("eventId") ? node.get("eventId").asText() : "unknown";
        } catch (Exception e) {
            return "unknown";
        }
    }

    private static String envOrDefault(String key, String def) {
        var val = System.getenv(key);
        return val != null ? val : def;
    }

    public static class TenantContext {
        private static final ThreadLocal<String> tenantHolder = new ThreadLocal<>();

        public static void setTenantId(String tenantId) {
            tenantHolder.set(tenantId);
        }

        public static String getTenantId() {
            return tenantHolder.get();
        }

        public static void clear() {
            tenantHolder.remove();
        }
    }
}
