package com.certiflow.integration;

import com.amazonaws.services.dynamodbv2.model.*;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class DynamoDbPersistenceTest extends BaseIntegrationTest {

    @Test
    void shouldSaveAndRetrieveTenant() {
        Map<String, AttributeValue> tenant = createTenantItem("tenant-save-1", "Save Test Corp");
        putItem(tenant);

        Map<String, AttributeValue> retrieved = getItem("TENANT#tenant-save-1", "PROFILE#tenant-save-1");
        assertNotNull(retrieved);
        assertEquals("tenant-save-1", retrieved.get("tenantId").getS());
        assertEquals("Save Test Corp", retrieved.get("name").getS());
        assertEquals("ACTIVE", retrieved.get("status").getS());
    }

    @Test
    void shouldSaveAndRetrieveUser() {
        String tenantId = "tenant-users-1";
        createTenantItem(tenantId, "Users Test Corp");
        putItem(createTenantItem(tenantId, "Users Test Corp"));

        Map<String, AttributeValue> user = createUserItem(tenantId, "user-1", "joao@test.com", "ANALYST");
        putItem(user);

        Map<String, AttributeValue> retrieved = getItem("TENANT#" + tenantId, "USER#user-1");
        assertNotNull(retrieved);
        assertEquals("user-1", retrieved.get("userId").getS());
        assertEquals("joao@test.com", retrieved.get("email").getS());
        assertEquals("ANALYST", retrieved.get("role").getS());
    }

    @Test
    void shouldQueryUserByEmailUsingGSI() {
        String tenantId = "tenant-gsi-1";
        putItem(createTenantItem(tenantId, "GSI Test Corp"));
        putItem(createUserItem(tenantId, "user-gsi-1", "maria@gsi.com", "ADMIN"));

        QueryRequest query = new QueryRequest()
            .withTableName(mainTableName)
            .withIndexName("GSI1")
            .withKeyConditionExpression("GSI1PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("USER#maria@gsi.com")));

        QueryResult result = dynamoClient.query(query);
        assertEquals(1, result.getItems().size());
        assertEquals("maria@gsi.com", result.getItems().get(0).get("email").getS());
    }

    @Test
    void shouldReturnEmptyWhenEmailNotFound() {
        QueryRequest query = new QueryRequest()
            .withTableName(mainTableName)
            .withIndexName("GSI1")
            .withKeyConditionExpression("GSI1PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("USER#nonexistent@test.com")));

        QueryResult result = dynamoClient.query(query);
        assertTrue(result.getItems().isEmpty());
    }

    @Test
    void shouldPaginateResults() {
        String tenantId = "tenant-pagination-1";
        putItem(createTenantItem(tenantId, "Pagination Test"));

        for (int i = 0; i < 15; i++) {
            Map<String, AttributeValue> user = createUserItem(tenantId, "user-page-" + i, "user" + i + "@page.com", "USER");
            putItem(user);
        }

        QueryRequest query = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk AND begins_with(SK, :skPrefix)")
            .withExpressionAttributeValues(Map.of(
                ":pk", new AttributeValue("TENANT#" + tenantId),
                ":skPrefix", new AttributeValue("USER#")
            ))
            .withLimit(5);

        QueryResult page1 = dynamoClient.query(query);
        assertEquals(5, page1.getItems().size());
        assertNotNull(page1.getLastEvaluatedKey());

        query.withExclusiveStartKey(page1.getLastEvaluatedKey());
        QueryResult page2 = dynamoClient.query(query);
        assertEquals(5, page2.getItems().size());
        assertNotNull(page2.getLastEvaluatedKey());

        query.withExclusiveStartKey(page2.getLastEvaluatedKey());
        QueryResult page3 = dynamoClient.query(query);
        assertEquals(5, page3.getItems().size());

        query.withExclusiveStartKey(page3.getLastEvaluatedKey());
        QueryResult page4 = dynamoClient.query(query);
        assertTrue(page4.getItems().isEmpty());
    }

    @Test
    void shouldUpdateWithOptimisticLocking() {
        String tenantId = "tenant-optimistic-1";
        putItem(createTenantItem(tenantId, "Optimistic Lock Corp"));

        Map<String, AttributeValue> item = getItem("TENANT#" + tenantId, "PROFILE#" + tenantId);
        assertNotNull(item);

        Map<String, AttributeValue> updateKey = Map.of(
            "PK", new AttributeValue("TENANT#" + tenantId),
            "SK", new AttributeValue("PROFILE#" + tenantId)
        );

        Map<String, AttributeValue> expressionValues = new HashMap<>();
        expressionValues.put(":newName", new AttributeValue("Updated Corp"));
        expressionValues.put(":expectedVersion", item.get("version") != null
            ? item.get("version") : new AttributeValue().withN("0"));

        try {
            dynamoClient.updateItem(new UpdateItemRequest()
                .withTableName(mainTableName)
                .withKey(updateKey)
                .withUpdateExpression("SET #name = :newName")
                .withConditionExpression("attribute_exists(PK) AND (attribute_not_exists(version) OR version = :expectedVersion)")
                .withExpressionAttributeNames(Map.of("#name", "name"))
                .withExpressionAttributeValues(expressionValues));
        } catch (ConditionalCheckFailedException e) {
            fail("Optimistic lock should not fail on first update: " + e.getMessage());
        }

        Map<String, AttributeValue> updated = getItem("TENANT#" + tenantId, "PROFILE#" + tenantId);
        assertEquals("Updated Corp", updated.get("name").getS());
    }

    @Test
    void shouldEnforceCrossTenantIsolation() {
        String tenantA = "tenant-iso-a";
        String tenantB = "tenant-iso-b";

        putItem(createTenantItem(tenantA, "Tenant A"));
        putItem(createTenantItem(tenantB, "Tenant B"));
        putItem(createSupplierItem(tenantA, "supplier-iso-1", "Supplier A1"));

        QueryRequest queryA = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantA)));

        QueryResult resultA = dynamoClient.query(queryA);
        assertTrue(resultA.getItems().stream().anyMatch(
            item -> "Supplier A1".equals(item.get("name") != null ? item.get("name").getS() : null)
        ));

        QueryRequest queryB = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantB)));

        QueryResult resultB = dynamoClient.query(queryB);
        assertTrue(resultB.getItems().stream().noneMatch(
            item -> item.get("name") != null && "Supplier A1".equals(item.get("name").getS())
        ));
    }

    @Test
    void shouldEnforceTenantIsolationOnUpdate() {
        String tenantA = "tenant-upd-a";
        String tenantB = "tenant-upd-b";

        putItem(createTenantItem(tenantA, "Tenant A"));
        putItem(createTenantItem(tenantB, "Tenant B"));
        putItem(createSupplierItem(tenantA, "supplier-upd-1", "Supplier A1"));

        Map<String, AttributeValue> wrongKey = Map.of(
            "PK", new AttributeValue("TENANT#" + tenantB),
            "SK", new AttributeValue("SUPPLIER#supplier-upd-1")
        );

        Map<String, AttributeValue> retrieved = dynamoClient.getItem(mainTableName, wrongKey).getItem();
        assertNull(retrieved, "Tenant B should not be able to access Tenant A's supplier");
    }

    @Test
    void shouldStoreMultipleEntityTypesForSameTenant() {
        String tenantId = "tenant-multi-entity";
        putItem(createTenantItem(tenantId, "Multi Entity Corp"));
        putItem(createUserItem(tenantId, "u1", "user1@multi.com", "ADMIN"));
        putItem(createSupplierItem(tenantId, "s1", "Supplier Multi"));

        QueryRequest query = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantId)));

        QueryResult result = dynamoClient.query(query);
        assertEquals(3, result.getItems().size());
    }

    @Test
    void shouldDeleteItem() {
        String tenantId = "tenant-delete-1";
        putItem(createTenantItem(tenantId, "Delete Corp"));

        assertNotNull(getItem("TENANT#" + tenantId, "PROFILE#" + tenantId));

        dynamoClient.deleteItem(mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("PROFILE#" + tenantId)));

        assertNull(getItem("TENANT#" + tenantId, "PROFILE#" + tenantId));
    }
}
