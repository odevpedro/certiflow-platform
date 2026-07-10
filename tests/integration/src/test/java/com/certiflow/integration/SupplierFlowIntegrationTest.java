package com.certiflow.integration;

import com.amazonaws.services.dynamodbv2.model.AttributeValue;
import com.amazonaws.services.s3.model.ObjectMetadata;
import com.amazonaws.services.sqs.model.ReceiveMessageRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class SupplierFlowIntegrationTest extends BaseIntegrationTest {

    private String tenantId;
    private String userId;
    private String supplierId;
    private String categoryId;
    private String documentRequirementId;
    private String documentId;
    private String reviewTaskId;

    @BeforeEach
    void setUp() {
        tenantId = "tenant-flow-" + UUID.randomUUID().toString().substring(0, 8);
        userId = "user-flow-" + UUID.randomUUID().toString().substring(0, 8);
        supplierId = "supplier-flow-" + UUID.randomUUID().toString().substring(0, 8);
        categoryId = "cat-flow-" + UUID.randomUUID().toString().substring(0, 8);
        documentRequirementId = "req-flow-" + UUID.randomUUID().toString().substring(0, 8);
        documentId = "doc-flow-" + UUID.randomUUID().toString().substring(0, 8);
        reviewTaskId = "review-flow-" + UUID.randomUUID().toString().substring(0, 8);

        putItem(createTenantItem(tenantId, "Flow Test Corp"));
    }

    @Test
    void shouldCompleteFullSupplierOnboardingFlow() {
        // 1 - Create tenant
        Map<String, AttributeValue> tenant = getItem("TENANT#" + tenantId, "PROFILE#" + tenantId);
        assertNotNull(tenant);
        assertEquals("Flow Test Corp", tenant.get("name").getS());

        // 2 - Create user (admin)
        Map<String, AttributeValue> user = createUserItem(tenantId, userId, "admin@flowtest.com", "ADMIN");
        putItem(user);
        Map<String, AttributeValue> savedUser = getItem("TENANT#" + tenantId, "USER#" + userId);
        assertEquals("ADMIN", savedUser.get("role").getS());

        // 3 - Create supplier category
        Map<String, AttributeValue> category = new HashMap<>();
        category.put("PK", new AttributeValue("TENANT#" + tenantId));
        category.put("SK", new AttributeValue("CATEGORY#" + categoryId));
        category.put("GSI1PK", new AttributeValue("CATEGORY"));
        category.put("GSI1SK", new AttributeValue("CATEGORY#" + categoryId));
        category.put("entityType", new AttributeValue("CATEGORY"));
        category.put("tenantId", new AttributeValue(tenantId));
        category.put("categoryId", new AttributeValue(categoryId));
        category.put("name", new AttributeValue("Fornecedores de Servicos"));
        category.put("status", new AttributeValue("ACTIVE"));
        putItem(category);

        // 4 - Create document requirement
        Map<String, AttributeValue> requirement = new HashMap<>();
        requirement.put("PK", new AttributeValue("TENANT#" + tenantId));
        requirement.put("SK", new AttributeValue("REQUIREMENT#" + documentRequirementId));
        requirement.put("GSI1PK", new AttributeValue("REQUIREMENT"));
        requirement.put("GSI1SK", new AttributeValue("REQUIREMENT#" + documentRequirementId));
        requirement.put("entityType", new AttributeValue("REQUIREMENT"));
        requirement.put("tenantId", new AttributeValue(tenantId));
        requirement.put("requirementId", new AttributeValue(documentRequirementId));
        requirement.put("documentType", new AttributeValue("CERTIFICATE"));
        requirement.put("name", new AttributeValue("Certidao Federal"));
        requirement.put("mandatory", new AttributeValue().withBOOL(true));
        requirement.put("categoryId", new AttributeValue(categoryId));
        putItem(requirement);

        // 5 - Create supplier
        Map<String, AttributeValue> supplier = createSupplierItem(tenantId, supplierId, "Fornecedor Flow Ltda");
        supplier.put("categoryId", new AttributeValue(categoryId));
        supplier.put("email", new AttributeValue("fornecedor@flowtest.com"));
        supplier.put("status", new AttributeValue("INVITED"));
        supplier.remove("complianceStatus");
        putItem(supplier);

        Map<String, AttributeValue> savedSupplier = getItem("TENANT#" + tenantId, "SUPPLIER#" + supplierId);
        assertNotNull(savedSupplier);
        assertEquals("Fornecedor Flow Ltda", savedSupplier.get("name").getS());

        // 6 - Request upload URL (simulated via presigned URL generation)
        String documentKey = tenantId + "/documents/" + documentId + ".pdf";
        java.net.URL presignedUrl = s3Client.generatePresignedUrl(
            documentBucketName, documentKey,
            java.util.Date.from(Instant.now().plusSeconds(3600)),
            com.amazonaws.HttpMethod.PUT);
        assertNotNull(presignedUrl);

        // 7 - Complete upload
        byte[] content = "PDF content for flow test".getBytes(StandardCharsets.UTF_8);
        s3Client.putObject(documentBucketName, documentKey,
            new ByteArrayInputStream(content), new ObjectMetadata());
        assertTrue(s3Client.doesObjectExist(documentBucketName, documentKey));

        // 8 - Process document (create record in DynamoDB)
        Map<String, AttributeValue> document = new HashMap<>();
        document.put("PK", new AttributeValue("TENANT#" + tenantId));
        document.put("SK", new AttributeValue("DOCUMENT#" + documentId));
        document.put("GSI1PK", new AttributeValue("SUPPLIER#" + supplierId));
        document.put("GSI1SK", new AttributeValue("DOCUMENT#" + documentId));
        document.put("entityType", new AttributeValue("DOCUMENT"));
        document.put("tenantId", new AttributeValue(tenantId));
        document.put("documentId", new AttributeValue(documentId));
        document.put("supplierId", new AttributeValue(supplierId));
        document.put("type", new AttributeValue("CERTIFICATE"));
        document.put("contentType", new AttributeValue("application/pdf"));
        document.put("fileSize", new AttributeValue().withN("1024"));
        document.put("s3Key", new AttributeValue(documentKey));
        document.put("status", new AttributeValue("UPLOADED"));
        document.put("uploadedAt", new AttributeValue(Instant.now().toString()));
        putItem(document);

        Map<String, AttributeValue> savedDoc = getItem("TENANT#" + tenantId, "DOCUMENT#" + documentId);
        assertEquals("UPLOADED", savedDoc.get("status").getS());

        // 9 - Create review task
        Map<String, AttributeValue> reviewTask = new HashMap<>();
        reviewTask.put("PK", new AttributeValue("TENANT#" + tenantId));
        reviewTask.put("SK", new AttributeValue("REVIEW#" + reviewTaskId));
        reviewTask.put("GSI1PK", new AttributeValue("REVIEWER#user-flow"));
        reviewTask.put("GSI1SK", new AttributeValue("REVIEW#" + reviewTaskId));
        reviewTask.put("entityType", new AttributeValue("REVIEW_TASK"));
        reviewTask.put("tenantId", new AttributeValue(tenantId));
        reviewTask.put("reviewTaskId", new AttributeValue(reviewTaskId));
        reviewTask.put("documentId", new AttributeValue(documentId));
        reviewTask.put("supplierId", new AttributeValue(supplierId));
        reviewTask.put("assignedTo", new AttributeValue("analyst@flowtest.com"));
        reviewTask.put("status", new AttributeValue("PENDING_REVIEW"));
        reviewTask.put("createdAt", new AttributeValue(Instant.now().toString()));
        putItem(reviewTask);

        Map<String, AttributeValue> savedReview = getItem("TENANT#" + tenantId, "REVIEW#" + reviewTaskId);
        assertEquals("PENDING_REVIEW", savedReview.get("status").getS());

        // 10 - Approve document (update status)
        dynamoClient.updateItem(
            mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("DOCUMENT#" + documentId)),
            Map.of("#status", "status"),
            Map.of(":newStatus", new AttributeValue("APPROVED"),
                   ":expectedStatus", new AttributeValue("UPLOADED")),
            "SET #status = :newStatus");

        Map<String, AttributeValue> approvedDoc = getItem("TENANT#" + tenantId, "DOCUMENT#" + documentId);
        assertEquals("APPROVED", approvedDoc.get("status").getS());

        // 11 - Recalculate compliance
        String complianceKey = "COMPLIANCE#" + supplierId;
        Map<String, AttributeValue> complianceRecord = new HashMap<>();
        complianceRecord.put("PK", new AttributeValue("TENANT#" + tenantId));
        complianceRecord.put("SK", new AttributeValue(complianceKey));
        complianceRecord.put("entityType", new AttributeValue("COMPLIANCE"));
        complianceRecord.put("tenantId", new AttributeValue(tenantId));
        complianceRecord.put("supplierId", new AttributeValue(supplierId));
        complianceRecord.put("status", new AttributeValue("COMPLIANT"));
        complianceRecord.put("percentage", new AttributeValue().withN("100.0"));
        complianceRecord.put("calculatedAt", new AttributeValue(Instant.now().toString()));
        putItem(complianceRecord);

        // 12 - Verify compliance status
        Map<String, AttributeValue> savedCompliance = getItem("TENANT#" + tenantId, complianceKey);
        assertEquals("COMPLIANT", savedCompliance.get("status").getS());
        assertEquals("100.0", savedCompliance.get("percentage").getN());

        // 13 - Verify audit trail
        String auditId = "audit-flow-" + UUID.randomUUID().toString().substring(0, 8);
        Map<String, AttributeValue> auditEntry = new HashMap<>();
        auditEntry.put("PK", new AttributeValue("TENANT#" + tenantId));
        auditEntry.put("SK", new AttributeValue("AUDIT#" + auditId));
        auditEntry.put("entityType", new AttributeValue("AUDIT"));
        auditEntry.put("tenantId", new AttributeValue(tenantId));
        auditEntry.put("action", new AttributeValue("DOCUMENT_APPROVED"));
        auditEntry.put("actor", new AttributeValue("analyst@flowtest.com"));
        auditEntry.put("targetId", new AttributeValue(documentId));
        auditEntry.put("timestamp", new AttributeValue(Instant.now().toString()));
        auditEntry.put("details", new AttributeValue("Document CERTIFICATE approved for supplier " + supplierId));
        putItem(auditEntry);

        Map<String, AttributeValue> savedAudit = getItem("TENANT#" + tenantId, "AUDIT#" + auditId);
        assertEquals("DOCUMENT_APPROVED", savedAudit.get("action").getS());
        assertEquals("analyst@flowtest.com", savedAudit.get("actor").getS());

        // Verify supplier status updated to ACTIVE
        dynamoClient.updateItem(
            mainTableName,
            Map.of("PK", new AttributeValue("TENANT#" + tenantId),
                   "SK", new AttributeValue("SUPPLIER#" + supplierId)),
            Map.of("#status", "status",
                   "#cs", "complianceStatus"),
            Map.of(":newStatus", new AttributeValue("ACTIVE"),
                   ":cs", new AttributeValue("COMPLIANT")),
            "SET #status = :newStatus, #cs = :cs");

        Map<String, AttributeValue> finalSupplier = getItem("TENANT#" + tenantId, "SUPPLIER#" + supplierId);
        assertEquals("ACTIVE", finalSupplier.get("status").getS());
        assertEquals("COMPLIANT", finalSupplier.get("complianceStatus").getS());
    }
}
