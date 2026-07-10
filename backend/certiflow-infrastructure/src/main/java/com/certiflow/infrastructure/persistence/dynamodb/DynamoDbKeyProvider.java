package com.certiflow.infrastructure.persistence.dynamodb;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

public final class DynamoDbKeyProvider {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        .withZone(ZoneOffset.UTC);

    private DynamoDbKeyProvider() {}

    public static String tenantPk(String tenantId) {
        return "TENANT#" + tenantId;
    }

    public static String tenantSk() {
        return "TENANT";
    }

    public static String userSk(String userId) {
        return "USER#" + userId;
    }

    public static String supplierPk(String supplierId) {
        return "SUPPLIER#" + supplierId;
    }

    public static String supplierSk() {
        return "SUPPLIER";
    }

    public static String documentPk(String documentId) {
        return "DOCUMENT#" + documentId;
    }

    public static String documentSk() {
        return "DOCUMENT";
    }

    public static String versionSk(int version) {
        return "VERSION#" + version;
    }

    public static String reviewTaskPk(String taskId) {
        return "REVIEW_TASK#" + taskId;
    }

    public static String reviewTaskSk() {
        return "REVIEW_TASK";
    }

    public static String auditPk(String tenantId, String date) {
        return "AUDIT#" + tenantId + "#" + date;
    }

    public static String auditSk(String eventId) {
        return "EVENT#" + eventId;
    }

    public static String auditPkByDate(String tenantId, Instant instant) {
        return "AUDIT#" + tenantId + "#" + DATE_FORMATTER.format(instant);
    }

    public static String compliancePk(String snapshotId) {
        return "COMPLIANCE#" + snapshotId;
    }

    public static String complianceSk() {
        return "COMPLIANCE";
    }

    public static String supplierComplianceSk(String supplierId) {
        return "COMPLIANCE#" + supplierId;
    }

    public static String categorySk(String categoryId) {
        return "CATEGORY#" + categoryId;
    }

    public static String requirementSk(String requirementId) {
        return "REQUIREMENT#" + requirementId;
    }

    public static String notificationSk(String notificationId) {
        return "NOTIFICATION#" + notificationId;
    }

    public static String subscriptionSk() {
        return "SUBSCRIPTION";
    }

    public static String usageCounterSk(String metricType) {
        return "USAGE#" + metricType;
    }

    public static String outboxSk(String outboxId) {
        return "OUTBOX#" + outboxId;
    }

    public static String gsi1Pk(String tenantId) {
        return tenantId;
    }

    public static String gsi1Sk(String status) {
        return status;
    }

    public static String gsi2Pk(String documentId) {
        return documentId;
    }

    public static String gsi2Sk(String expiresAt) {
        return expiresAt;
    }

    public static String gsi3Pk(String tenantId) {
        return tenantId;
    }

    public static String gsi3Sk(String assignedTo) {
        return assignedTo;
    }

    public static String gsi4Pk(String tenantId) {
        return tenantId;
    }

    public static String gsi4Sk(String status) {
        return status;
    }

    public static String gsi5Pk(String supplierId) {
        return supplierId;
    }

    public static String gsi5Sk(String documentId) {
        return documentId;
    }

    public static String gsi6Pk(String email) {
        return email;
    }

    public static String gsi6Sk(String tenantId) {
        return tenantId;
    }

    public static String gsi7Pk(String status) {
        return status;
    }

    public static String gsi7Sk(String scheduledAt) {
        return scheduledAt;
    }

    public static String gsi8Pk(String tenantId) {
        return tenantId;
    }

    public static String gsi8Sk(String occurredAt) {
        return occurredAt;
    }

    public static String gsi9Pk(String status) {
        return status;
    }

    public static String gsi9Sk(String nextAttemptAt) {
        return nextAttemptAt;
    }
}
