package com.certiflow.infrastructure.persistence.dynamodb;

import software.amazon.awssdk.core.pagination.sliced.SlicedResult;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.DeleteItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemRequest;
import software.amazon.awssdk.services.dynamodb.model.GetItemResponse;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryRequest;
import software.amazon.awssdk.services.dynamodb.model.QueryResponse;
import software.amazon.awssdk.services.dynamodb.model.ScanRequest;
import software.amazon.awssdk.services.dynamodb.model.ScanResponse;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemResponse;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;

public abstract class DynamoDbRepository {

    protected static final String TABLE_NAME = "certiflow";
    protected static final String PK = "PK";
    protected static final String SK = "SK";
    protected static final String GSI1_PK = "GSI1PK";
    protected static final String GSI1_SK = "GSI1SK";
    protected static final String GSI2_PK = "GSI2PK";
    protected static final String GSI2_SK = "GSI2SK";
    protected static final String GSI3_PK = "GSI3PK";
    protected static final String GSI3_SK = "GSI3SK";
    protected static final String GSI4_PK = "GSI4PK";
    protected static final String GSI4_SK = "GSI4SK";
    protected static final String GSI5_PK = "GSI5PK";
    protected static final String GSI5_SK = "GSI5SK";
    protected static final String GSI6_PK = "GSI6PK";
    protected static final String GSI6_SK = "GSI6SK";
    protected static final String GSI7_PK = "GSI7PK";
    protected static final String GSI7_SK = "GSI7SK";
    protected static final String GSI8_PK = "GSI8PK";
    protected static final String GSI8_SK = "GSI8SK";
    protected static final String GSI9_PK = "GSI9PK";
    protected static final String GSI9_SK = "GSI9SK";

    protected static final String GSI1_NAME = "tenantId-status-index";
    protected static final String GSI2_NAME = "document-expiration-index";
    protected static final String GSI3_NAME = "tenant-assignee-index";
    protected static final String GSI4_NAME = "tenant-status-index";
    protected static final String GSI5_NAME = "supplier-document-index";
    protected static final String GSI6_NAME = "email-index";
    protected static final String GSI7_NAME = "notification-pending-index";
    protected static final String GSI8_NAME = "audit-date-index";
    protected static final String GSI9_NAME = "outbox-status-index";

    protected final DynamoDbClient dynamoDbClient;

    protected DynamoDbRepository(DynamoDbClient dynamoDbClient) {
        this.dynamoDbClient = dynamoDbClient;
    }

    protected Map<String, AttributeValue> getItem(Map<String, AttributeValue> key) {
        GetItemResponse response = dynamoDbClient.getItem(GetItemRequest.builder()
            .tableName(TABLE_NAME)
            .key(key)
            .build());
        return response.hasItem() ? response.item() : null;
    }

    protected Optional<Map<String, AttributeValue>> getItemOpt(Map<String, AttributeValue> key) {
        GetItemResponse response = dynamoDbClient.getItem(GetItemRequest.builder()
            .tableName(TABLE_NAME)
            .key(key)
            .build());
        return response.hasItem() ? Optional.of(response.item()) : Optional.empty();
    }

    protected void putItem(Map<String, AttributeValue> item) {
        dynamoDbClient.putItem(PutItemRequest.builder()
            .tableName(TABLE_NAME)
            .item(item)
            .build());
    }

    protected List<Map<String, AttributeValue>> query(String pkName, String pkValue) {
        return query(pkName, pkValue, null, null, null, false);
    }

    protected List<Map<String, AttributeValue>> query(String pkName, String pkValue, String skName, String skBeginsWith) {
        return query(pkName, pkValue, skName, skBeginsWith, null, false);
    }

    protected List<Map<String, AttributeValue>> query(String pkName, String pkValue, String indexName) {
        return query(pkName, pkValue, null, null, indexName, false);
    }

    protected List<Map<String, AttributeValue>> query(String pkName, String pkValue, String skName,
                                                       String skConditionExpression, String indexName, boolean scanIndexForward) {
        Map<String, String> expressionAttributeNames = new HashMap<>();
        expressionAttributeNames.put("#pk", pkName);
        String keyConditionExpression = "#pk = :pkValue";

        Map<String, AttributeValue> expressionAttributeValues = new HashMap<>();
        expressionAttributeValues.put(":pkValue", AttributeValue.fromS(pkValue));

        if (skName != null && skConditionExpression != null && !skConditionExpression.isBlank()) {
            expressionAttributeNames.put("#sk", skName);
            keyConditionExpression += " AND begins_with(#sk, :skValue)";
            expressionAttributeValues.put(":skValue", AttributeValue.fromS(skConditionExpression));
        }

        QueryRequest.Builder builder = QueryRequest.builder()
            .tableName(TABLE_NAME)
            .keyConditionExpression(keyConditionExpression)
            .expressionAttributeNames(expressionAttributeNames)
            .expressionAttributeValues(expressionAttributeValues)
            .scanIndexForward(scanIndexForward);

        if (indexName != null && !indexName.isBlank()) {
            builder.indexName(indexName);
        }

        QueryResponse response = dynamoDbClient.query(builder.build());
        return response.items();
    }

    protected List<Map<String, AttributeValue>> queryAll(String pkName, String pkValue) {
        return query(pkName, pkValue);
    }

    protected List<Map<String, AttributeValue>> queryAllWithPagination(String pkName, String pkValue, int limit,
                                                                        Map<String, AttributeValue> lastEvaluatedKey) {
        QueryRequest.Builder builder = QueryRequest.builder()
            .tableName(TABLE_NAME)
            .keyConditionExpression("#pk = :pkValue")
            .expressionAttributeNames(Map.of("#pk", pkName))
            .expressionAttributeValues(Map.of(":pkValue", AttributeValue.fromS(pkValue)))
            .limit(limit);

        if (lastEvaluatedKey != null && !lastEvaluatedKey.isEmpty()) {
            builder.exclusiveStartKey(lastEvaluatedKey);
        }

        QueryResponse response = dynamoDbClient.query(builder.build());
        return response.items();
    }

    protected List<Map<String, AttributeValue>> scan() {
        ScanResponse response = dynamoDbClient.scan(ScanRequest.builder()
            .tableName(TABLE_NAME)
            .build());
        return response.items();
    }

    protected List<Map<String, AttributeValue>> scanWithFilter(String filterExpression,
                                                                Map<String, String> expressionAttributeNames,
                                                                Map<String, AttributeValue> expressionAttributeValues) {
        ScanResponse response = dynamoDbClient.scan(ScanRequest.builder()
            .tableName(TABLE_NAME)
            .filterExpression(filterExpression)
            .expressionAttributeNames(expressionAttributeNames)
            .expressionAttributeValues(expressionAttributeValues)
            .build());
        return response.items();
    }

    protected UpdateItemResponse updateItem(Map<String, AttributeValue> key,
                                            String updateExpression,
                                            Map<String, String> expressionAttributeNames,
                                            Map<String, AttributeValue> expressionAttributeValues) {
        return dynamoDbClient.updateItem(UpdateItemRequest.builder()
            .tableName(TABLE_NAME)
            .key(key)
            .updateExpression(updateExpression)
            .expressionAttributeNames(expressionAttributeNames)
            .expressionAttributeValues(expressionAttributeValues)
            .build());
    }

    protected void deleteItem(Map<String, AttributeValue> key) {
        dynamoDbClient.deleteItem(DeleteItemRequest.builder()
            .tableName(TABLE_NAME)
            .key(key)
            .build());
    }

    protected Map<String, AttributeValue> buildKey(String pk, String sk) {
        Map<String, AttributeValue> key = new HashMap<>();
        key.put(PK, AttributeValue.fromS(pk));
        key.put(SK, AttributeValue.fromS(sk));
        return key;
    }
}
