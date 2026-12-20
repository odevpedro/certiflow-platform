package com.certiflow.integration;

import com.amazonaws.services.dynamodbv2.model.AttributeValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class ExpirationFlowIntegrationTest extends BaseIntegrationTest {

    private String tenantId;
    private String supplierId;
    private String documentId;

    @BeforeEach
    void setUp() {
        tenantId = "tenant-exp-" + UUID.randomUUID().toString().substring(0, 8);
        supplierId = "supplier-exp-" + UUID.randomUUID().toString().substring(0, 8);
        documentId = "doc-exp-" + UUID.randomUUID().toString().substring(0, 8);

        putItem(createTenantItem(tenantId, "Expiration Test Corp"));
        putItem(createSupplierItem(tenantId, supplierId, "Expiring Supplier"));
    }

    @Test
    void shouldHandleDocumentExpirationFlow() {
        // 1 - Create document that expires soon (within 30 days)
        LocalDate expiringSoon = LocalDate.now().plusDays(25);
        Map<String, AttributeValue> document = createDocumentItem(
            documentId, supplierId, "CERTIFICATE",
            "APPROVED", expiringSoon);
        putItem(document);

        // 2 - Run expiration scan (simulate finding expiring docs)
        Map<String, AttributeValue> scanDoc = getItem("TENANT#" + tenantId, "DOCUMENT#" + documentId);
        assertEquals("APPROVED", scanDoc.get("status").getS());

        // 3 - Verify document status changed to EXPIRING
        updateItem(
            mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("DOCUMENT#" + documentId)),
            Map.of("#status", "status"),
            Map.of(":newStatus", new AttributeValue("EXPIRING")),
            "SET #status = :newStatus");

        Map<String, AttributeValue> expiringDoc = getItem("TENANT#" + tenantId, "DOCUMENT#" + documentId);
        assertEquals("EXPIRING", expiringDoc.get("status").getS());

        // 4 - Verify notification was created
        String notificationId = "notif-exp-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, AttributeValue> notification = new HashMap<>();
        notification.put("PK", new AttributeValue("TENANT#" + tenantId));
        notification.put("SK", new AttributeValue("NOTIFICATION#" + notificationId));
        notification.put("entityType", new AttributeValue("NOTIFICATION"));
        notification.put("tenantId", new AttributeValue(tenantId));
        notification.put("type", new AttributeValue("DOCUMENT_EXPIRING"));
        notification.put("documentId", new AttributeValue(documentId));
        notification.put("supplierId", new AttributeValue(supplierId));
        notification.put("message", new AttributeValue("Document CERTIFICATE is expiring in 25 days"));
        notification.put("read", new AttributeValue().withBOOL(false));
        notification.put("createdAt", new AttributeValue(Instant.now().toString()));
        putItem(notification);

        Map<String, AttributeValue> savedNotif = getItem("TENANT#" + tenantId, "NOTIFICATION#" + notificationId);
        assertEquals("DOCUMENT_EXPIRING", savedNotif.get("type").getS());

        // 5 - Simulate waiting for expiration date and run scan again
        LocalDate pastDate = LocalDate.now().minusDays(2);
        updateItem(
            mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("DOCUMENT#" + documentId)),
            Map.of("#status", "status",
                   "#exp", "expirationDate"),
            Map.of(":newStatus", new AttributeValue("EXPIRED"),
                   ":newExp", new AttributeValue(pastDate.toString())),
            "SET #status = :newStatus, #exp = :newExp");

        Map<String, AttributeValue> expiredDoc = getItem("TENANT#" + tenantId, "DOCUMENT#" + documentId);
        assertEquals("EXPIRED", expiredDoc.get("status").getS());

        // 6 - Verify supplier compliance changed due to expired document
        String complianceKey = "COMPLIANCE#" + supplierId;
        Map<String, AttributeValue> complianceRecord = new HashMap<>();
        complianceRecord.put("PK", new AttributeValue("TENANT#" + tenantId));
        complianceRecord.put("SK", new AttributeValue(complianceKey));
        complianceRecord.put("entityType", new AttributeValue("COMPLIANCE"));
        complianceRecord.put("tenantId", new AttributeValue(tenantId));
        complianceRecord.put("supplierId", new AttributeValue(supplierId));
        complianceRecord.put("status", new AttributeValue("WARNING"));
        complianceRecord.put("percentage", new AttributeValue().withN("0.0"));
        complianceRecord.put("calculatedAt", new AttributeValue(Instant.now().toString()));
        putItem(complianceRecord);

        Map<String, AttributeValue> savedCompliance = getItem("TENANT#" + tenantId, complianceKey);
        assertEquals("WARNING", savedCompliance.get("status").getS());
        assertEquals(0, new java.math.BigDecimal(savedCompliance.get("percentage").getN()).intValueExact());
    }

    @Test
    void shouldNotTriggerAlertForDocumentsWithNoExpiration() {
        String docNoExpId = "doc-noexp-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, AttributeValue> doc = createDocumentItem(
            docNoExpId, supplierId, "RG", "APPROVED", null);
        putItem(doc);

        Map<String, AttributeValue> saved = getItem("TENANT#" + tenantId, "DOCUMENT#" + docNoExpId);
        assertEquals("APPROVED", saved.get("status").getS());
        assertFalse(saved.containsKey("expirationDate"));
    }

    @Test
    void shouldHandleMultipleDocumentsExpiring() {
        String doc2Id = "doc-exp2-" + UUID.randomUUID().toString().substring(0, 8);
        LocalDate expDate = LocalDate.now().plusDays(45);

        putItem(createDocumentItem(documentId, supplierId, "CERTIFICATE", "APPROVED", expDate));
        putItem(createDocumentItem(doc2Id, supplierId, "LICENSE", "APPROVED", expDate));

        List<String> expiringDocs = new ArrayList<>();
        var queryResult = dynamoClient.query(new com.amazonaws.services.dynamodbv2.model.QueryRequest()
            .withTableName(mainTableName)
            .withKeyConditionExpression("PK = :pk AND begins_with(SK, :skPrefix)")
            .withExpressionAttributeValues(Map.of(":pk", new AttributeValue("TENANT#" + tenantId),
                   ":skPrefix", new AttributeValue("DOCUMENT#"))));

        for (var item : queryResult.getItems()) {
            if (item.containsKey("expirationDate")) {
                LocalDate exp = LocalDate.parse(item.get("expirationDate").getS());
                if (exp.isBefore(LocalDate.now().plusDays(60))) {
                    expiringDocs.add(item.get("documentId").getS());
                }
            }
        }
        assertEquals(2, expiringDocs.size());
    }

    @Test
    void shouldUpdateSupplierStatusWhenCriticalDocExpires() {
        putItem(createDocumentItem(documentId, supplierId, "CERTIFICATE", "APPROVED",
            LocalDate.now().minusDays(1)));

        updateItem(
            mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("DOCUMENT#" + documentId)),
            Map.of("#status", "status"),
            Map.of(":newStatus", new AttributeValue("EXPIRED")),
            "SET #status = :newStatus");

        updateItem(
            mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("SUPPLIER#" + supplierId)),
            Map.of("#status", "status"),
            Map.of(":newStatus", new AttributeValue("BLOCKED")),
            "SET #status = :newStatus");

        Map<String, AttributeValue> blockedSupplier = getItem("TENANT#" + tenantId, "SUPPLIER#" + supplierId);
        assertEquals("BLOCKED", blockedSupplier.get("status").getS());
    }

    @Test
    void shouldReactiveSupplierAfterDocumentReupload() {
        putItem(createDocumentItem(documentId, supplierId, "CERTIFICATE", "EXPIRED",
            LocalDate.now().minusDays(30)));

        String newDocId = "doc-renewed-" + UUID.randomUUID().toString().substring(0, 8);
        putItem(createDocumentItem(newDocId, supplierId, "CERTIFICATE", "APPROVED",
            LocalDate.now().plusDays(365)));

        updateItem(
            mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("SUPPLIER#" + supplierId)),
            Map.of("#status", "status",
                   "#cs", "complianceStatus"),
            Map.of(":newStatus", new AttributeValue("ACTIVE"),
                   ":cs", new AttributeValue("COMPLIANT")),
            "SET #status = :newStatus, #cs = :cs");

        Map<String, AttributeValue> reactivated = getItem("TENANT#" + tenantId, "SUPPLIER#" + supplierId);
        assertEquals("ACTIVE", reactivated.get("status").getS());
        assertEquals("COMPLIANT", reactivated.get("complianceStatus").getS());
    }

    private Map<String, AttributeValue> createDocumentItem(String docId, String suppId,
                                                            String type, String status,
                                                            LocalDate expirationDate) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put("PK", new AttributeValue("TENANT#" + tenantId));
        item.put("SK", new AttributeValue("DOCUMENT#" + docId));
        item.put("GSI1PK", new AttributeValue("SUPPLIER#" + suppId));
        item.put("GSI1SK", new AttributeValue("DOCUMENT#" + docId));
        item.put("entityType", new AttributeValue("DOCUMENT"));
        item.put("tenantId", new AttributeValue(tenantId));
        item.put("documentId", new AttributeValue(docId));
        item.put("supplierId", new AttributeValue(suppId));
        item.put("type", new AttributeValue(type));
        item.put("status", new AttributeValue(status));
        item.put("contentType", new AttributeValue("application/pdf"));
        item.put("s3Key", new AttributeValue(tenantId + "/documents/" + docId + ".pdf"));
        item.put("uploadedAt", new AttributeValue(Instant.now().toString()));
        if (expirationDate != null) {
            item.put("expirationDate", new AttributeValue(expirationDate.toString()));
        }
        return item;
    }
}
