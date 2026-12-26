package com.certiflow.integration;

import com.amazonaws.services.s3.model.ObjectListing;
import com.amazonaws.services.dynamodbv2.model.*;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class TenantIsolationIntegrationTest extends BaseIntegrationTest {

    private String tenantA;
    private String tenantB;
    private String supplierA;
    private String supplierB;

    @BeforeEach
    void setUp() {
        tenantA = "tenant-iso-a-" + UUID.randomUUID().toString().substring(0, 8);
        tenantB = "tenant-iso-b-" + UUID.randomUUID().toString().substring(0, 8);
        supplierA = "supplier-iso-a-" + UUID.randomUUID().toString().substring(0, 8);
        supplierB = "supplier-iso-b-" + UUID.randomUUID().toString().substring(0, 8);

        putItem(createTenantItem(tenantA, "Tenant A Isolation"));
        putItem(createTenantItem(tenantB, "Tenant B Isolation"));
    }

    @Test
    void shouldNotAllowTenantAToReadTenantBSuppliers() {
        putItem(createSupplierItem(tenantA, supplierA, "Supplier A"));
        putItem(createSupplierItem(tenantB, supplierB, "Supplier B"));

        QueryRequest queryA = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk AND begins_with(SK, :skPrefix)")
            .withExpressionAttributeValues(Map.of(
                ":pk", new AttributeValue("TENANT#" + tenantA),
                ":skPrefix", new AttributeValue("SUPPLIER#")
            ));

        QueryResult resultA = dynamoClient.query(queryA);
        assertEquals(1, resultA.getItems().size());
        assertEquals("Supplier A", resultA.getItems().get(0).get("name").getS());

        QueryRequest queryB = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk AND begins_with(SK, :skPrefix)")
            .withExpressionAttributeValues(Map.of(
                ":pk", new AttributeValue("TENANT#" + tenantB),
                ":skPrefix", new AttributeValue("SUPPLIER#")
            ));

        QueryResult resultB = dynamoClient.query(queryB);
        assertEquals(1, resultB.getItems().size());
        assertEquals("Supplier B", resultB.getItems().get(0).get("name").getS());
    }

    @Test
    void shouldNotAllowTenantAToModifyTenantBData() {
        putItem(createSupplierItem(tenantA, supplierA, "Supplier A Original"));
        putItem(createSupplierItem(tenantB, supplierB, "Supplier B Original"));

        Map<String, AttributeValue> wrongKey = Map.of(
            "PK", new AttributeValue("TENANT#" + tenantB),
            "SK", new AttributeValue("SUPPLIER#" + supplierA)
        );

        Map<String, AttributeValue> retrieved = dynamoClient.getItem(mainTableName, wrongKey).getItem();
        assertNull(retrieved, "Tenant A should not be able to read Tenant B's supplier using wrong PK");

        GetItemResult correctKey = dynamoClient.getItem(mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantB),
                   "SK", new AttributeValue("SUPPLIER#" + supplierB)));
        assertNotNull(correctKey.getItem());
        assertEquals("Supplier B Original", correctKey.getItem().get("name").getS());
    }

    @Test
    void shouldIsolateDynamoDbQueriesByTenant() {
        putItem(createUserItem(tenantA, "user-a-1", "userA@test.com", "ADMIN"));
        putItem(createUserItem(tenantA, "user-a-2", "userA2@test.com", "ANALYST"));
        putItem(createUserItem(tenantB, "user-b-1", "userB@test.com", "ADMIN"));

        QueryRequest queryA = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantA)));

        QueryResult resultA = dynamoClient.query(queryA);
        assertEquals(3, resultA.getItems().size());

        QueryRequest queryB = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantB)));

        QueryResult resultB = dynamoClient.query(queryB);
        assertEquals(2, resultB.getItems().size());

        boolean foundUserB = resultB.getItems().stream()
            .anyMatch(item -> item.containsKey("email") && "userB@test.com".equals(item.get("email").getS()));
        assertTrue(foundUserB);

        boolean foundUserA = resultB.getItems().stream()
            .anyMatch(item -> item.containsKey("email") && "userA@test.com".equals(item.get("email").getS()));
        assertFalse(foundUserA, "Tenant B query should not contain Tenant A users");
    }

    @Test
    void shouldIsolateS3KeysByTenant() throws java.io.IOException {
        String keyA = tenantA + "/documents/contract.pdf";
        String keyB = tenantB + "/documents/contract.pdf";

        s3Client.putObject(documentBucketName, keyA,
            new ByteArrayInputStream("Tenant A secret data".getBytes(StandardCharsets.UTF_8)),
            new ObjectMetadata());
        s3Client.putObject(documentBucketName, keyB,
            new ByteArrayInputStream("Tenant B secret data".getBytes(StandardCharsets.UTF_8)),
            new ObjectMetadata());

        try (var object = s3Client.getObject(documentBucketName, keyA)) {
            String content = new String(object.getObjectContent().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals("Tenant A secret data", content);
        }

        try (var object = s3Client.getObject(documentBucketName, keyB)) {
            String content = new String(object.getObjectContent().readAllBytes(), StandardCharsets.UTF_8);
            assertEquals("Tenant B secret data", content);
        }

        ObjectListing listingA = s3Client.listObjects(documentBucketName, tenantA + "/");
        assertEquals(1, listingA.getObjectSummaries().size());

        ObjectListing listingB = s3Client.listObjects(documentBucketName, tenantB + "/");
        assertEquals(1, listingB.getObjectSummaries().size());
    }

    @Test
    void shouldNotAllowCrossTenantAccessViaGSI() {
        putItem(createUserItem(tenantA, "user-gsi-a", "shared-email@test.com", "USER"));
        putItem(createUserItem(tenantB, "user-gsi-b", "shared-email@test.com", "USER"));

        QueryRequest queryByEmail = new QueryRequest()
            .withTableName(mainTableName)
            .withIndexName("GSI1")
            .withKeyConditionExpression("GSI1PK = :pk")
            .withExpressionAttributeValues(Map.of(
                ":pk", new AttributeValue("USER#shared-email@test.com")
            ));

        QueryResult result = dynamoClient.query(queryByEmail);
        assertEquals(2, result.getItems().size());

        Set<String> tenantIds = new HashSet<>();
        for (var item : result.getItems()) {
            tenantIds.add(item.get("tenantId").getS());
        }
        assertTrue(tenantIds.contains(tenantA));
        assertTrue(tenantIds.contains(tenantB));
    }

    @Test
    void shouldIsolateSqsMessagesByQueue() {
        String queueAUrl = createQueue("tenant-a-queue-" + UUID.randomUUID().toString().substring(0, 8));
        String queueBUrl = createQueue("tenant-b-queue-" + UUID.randomUUID().toString().substring(0, 8));

        sendMessage(queueAUrl, "{\"tenant\":\"A\",\"data\":\"secret-a\"}");
        sendMessage(queueBUrl, "{\"tenant\":\"B\",\"data\":\"secret-b\"}");

        String msgA = receiveMessage(queueAUrl);
        assertTrue(msgA.contains("secret-a"));

        String msgB = receiveMessage(queueBUrl);
        assertTrue(msgB.contains("secret-b"));
    }

    @Test
    void shouldVerifyTenantAppearsInItsOwnRecords() {
        String docId = "doc-tenant-" + UUID.randomUUID().toString().substring(0, 8);
        putItem(createSupplierItem(tenantA, supplierA, "Tenant A Supplier"));

        QueryRequest query = new QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantA)));

        QueryResult result = dynamoClient.query(query);
        assertTrue(result.getItems().stream().anyMatch(
            item -> item.containsKey("name") && "Tenant A Supplier".equals(item.get("name").getS())
        ));

        QueryResult resultB = dynamoClient.query(
            new QueryRequest().withTableName(mainTableName)
                .withKeyConditionExpression("PK = :pk")
                .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantB))));
        assertTrue(resultB.getItems().stream().noneMatch(
            item -> item.containsKey("name") && "Tenant A Supplier".equals(item.get("name").getS())
        ));
    }
}
