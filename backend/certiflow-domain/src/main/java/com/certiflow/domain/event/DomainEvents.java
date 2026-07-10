package com.certiflow.domain.event;

import java.time.Instant;
import java.util.UUID;

public final class DomainEvents {

    private DomainEvents() {}

    // --- Tenant ---
    public record TenantCreated(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String name,
        String legalName,
        String documentNumber,
        String email
    ) implements DomainEvent {
        public TenantCreated(String tenantId, String name, String legalName, String documentNumber,
                             String email, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Tenant", tenantId,
                 null, null, actorId, Instant.now(),
                 name, legalName, documentNumber, email);
        }
        @Override public String eventType() { return "TENANT_CREATED"; }
    }

    // --- User ---
    public record UserInvited(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String email,
        String role
    ) implements DomainEvent {
        public UserInvited(String tenantId, String userId, String email, String role, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "User", userId,
                 null, null, actorId, Instant.now(), email, role);
        }
        @Override public String eventType() { return "USER_INVITED"; }
    }

    public record UserActivated(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String email
    ) implements DomainEvent {
        public UserActivated(String tenantId, String userId, String email, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "User", userId,
                 null, null, actorId, Instant.now(), email);
        }
        @Override public String eventType() { return "USER_ACTIVATED"; }
    }

    // --- Supplier ---
    public record SupplierInvited(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String legalName,
        String documentNumber,
        String email
    ) implements DomainEvent {
        public SupplierInvited(String tenantId, String supplierId, String legalName,
                               String documentNumber, String email, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Supplier", supplierId,
                 null, null, actorId, Instant.now(), legalName, documentNumber, email);
        }
        @Override public String eventType() { return "SUPPLIER_INVITED"; }
    }

    public record SupplierRegistered(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String legalName,
        String documentNumber
    ) implements DomainEvent {
        public SupplierRegistered(String tenantId, String supplierId, String legalName,
                                  String documentNumber, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Supplier", supplierId,
                 null, null, actorId, Instant.now(), legalName, documentNumber);
        }
        @Override public String eventType() { return "SUPPLIER_REGISTERED"; }
    }

    public record SupplierUpdated(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String legalName
    ) implements DomainEvent {
        public SupplierUpdated(String tenantId, String supplierId, String legalName, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Supplier", supplierId,
                 null, null, actorId, Instant.now(), legalName);
        }
        @Override public String eventType() { return "SUPPLIER_UPDATED"; }
    }

    public record SupplierApproved(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String legalName
    ) implements DomainEvent {
        public SupplierApproved(String tenantId, String supplierId, String legalName, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Supplier", supplierId,
                 null, null, actorId, Instant.now(), legalName);
        }
        @Override public String eventType() { return "SUPPLIER_APPROVED"; }
    }

    public record SupplierBlocked(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String reason
    ) implements DomainEvent {
        public SupplierBlocked(String tenantId, String supplierId, String reason, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Supplier", supplierId,
                 null, null, actorId, Instant.now(), reason);
        }
        @Override public String eventType() { return "SUPPLIER_BLOCKED"; }
    }

    public record SupplierUnblocked(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String legalName
    ) implements DomainEvent {
        public SupplierUnblocked(String tenantId, String supplierId, String legalName, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Supplier", supplierId,
                 null, null, actorId, Instant.now(), legalName);
        }
        @Override public String eventType() { return "SUPPLIER_UNBLOCKED"; }
    }

    // --- Document ---
    public record DocumentUploadRequested(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String supplierId,
        String requirementId,
        String requirementName
    ) implements DomainEvent {
        public DocumentUploadRequested(String tenantId, String documentId, String supplierId,
                                       String requirementId, String requirementName, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), supplierId, requirementId, requirementName);
        }
        @Override public String eventType() { return "DOCUMENT_UPLOAD_REQUESTED"; }
    }

    public record DocumentUploaded(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String originalFilename,
        long fileSizeBytes
    ) implements DomainEvent {
        public DocumentUploaded(String tenantId, String documentId, String originalFilename,
                                long fileSizeBytes, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), originalFilename, fileSizeBytes);
        }
        @Override public String eventType() { return "DOCUMENT_UPLOADED"; }
    }

    public record DocumentProcessingStarted(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        int version
    ) implements DomainEvent {
        public DocumentProcessingStarted(String tenantId, String documentId, int version, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), version);
        }
        @Override public String eventType() { return "DOCUMENT_PROCESSING_STARTED"; }
    }

    public record DocumentProcessed(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        int version,
        String sha256Hash
    ) implements DomainEvent {
        public DocumentProcessed(String tenantId, String documentId, int version,
                                 String sha256Hash, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), version, sha256Hash);
        }
        @Override public String eventType() { return "DOCUMENT_PROCESSED"; }
    }

    public record DocumentProcessingFailed(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        int version,
        String error
    ) implements DomainEvent {
        public DocumentProcessingFailed(String tenantId, String documentId, int version,
                                        String error, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), version, error);
        }
        @Override public String eventType() { return "DOCUMENT_PROCESSING_FAILED"; }
    }

    public record DocumentApproved(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String reviewerId,
        String reviewedVersionId
    ) implements DomainEvent {
        public DocumentApproved(String tenantId, String documentId, String reviewerId,
                                String reviewedVersionId, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), reviewerId, reviewedVersionId);
        }
        @Override public String eventType() { return "DOCUMENT_APPROVED"; }
    }

    public record DocumentRejected(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String reviewerId,
        String reason
    ) implements DomainEvent {
        public DocumentRejected(String tenantId, String documentId, String reviewerId,
                                String reason, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), reviewerId, reason);
        }
        @Override public String eventType() { return "DOCUMENT_REJECTED"; }
    }

    public record DocumentExpiring(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        int daysUntilExpiry
    ) implements DomainEvent {
        public DocumentExpiring(String tenantId, String documentId, int daysUntilExpiry, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), daysUntilExpiry);
        }
        @Override public String eventType() { return "DOCUMENT_EXPIRING"; }
    }

    public record DocumentExpired(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt
    ) implements DomainEvent {
        public DocumentExpired(String tenantId, String documentId, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now());
        }
        @Override public String eventType() { return "DOCUMENT_EXPIRED"; }
    }

    public record DocumentReplaced(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        int oldVersion,
        int newVersion
    ) implements DomainEvent {
        public DocumentReplaced(String tenantId, String documentId, int oldVersion,
                                int newVersion, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "SupplierDocument", documentId,
                 null, null, actorId, Instant.now(), oldVersion, newVersion);
        }
        @Override public String eventType() { return "DOCUMENT_REPLACED"; }
    }

    // --- Review Task ---
    public record ReviewTaskCreated(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String documentId,
        String documentVersionId
    ) implements DomainEvent {
        public ReviewTaskCreated(String tenantId, String taskId, String documentId,
                                 String documentVersionId, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "ReviewTask", taskId,
                 null, null, actorId, Instant.now(), documentId, documentVersionId);
        }
        @Override public String eventType() { return "REVIEW_TASK_CREATED"; }
    }

    public record ReviewTaskAssigned(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String assignedTo
    ) implements DomainEvent {
        public ReviewTaskAssigned(String tenantId, String taskId, String assignedTo, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "ReviewTask", taskId,
                 null, null, actorId, Instant.now(), assignedTo);
        }
        @Override public String eventType() { return "REVIEW_TASK_ASSIGNED"; }
    }

    public record ReviewTaskCompleted(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String decision,
        String reason
    ) implements DomainEvent {
        public ReviewTaskCompleted(String tenantId, String taskId, String decision,
                                   String reason, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "ReviewTask", taskId,
                 null, null, actorId, Instant.now(), decision, reason);
        }
        @Override public String eventType() { return "REVIEW_TASK_COMPLETED"; }
    }

    // --- Compliance ---
    public record ComplianceRecalculated(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String supplierId,
        double score,
        String status
    ) implements DomainEvent {
        public ComplianceRecalculated(String tenantId, String snapshotId, String supplierId,
                                      double score, String status, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "ComplianceSnapshot", snapshotId,
                 null, null, actorId, Instant.now(), supplierId, score, status);
        }
        @Override public String eventType() { return "COMPLIANCE_RECALCULATED"; }
    }

    public record ComplianceStatusChanged(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String supplierId,
        String previousStatus,
        String newStatus
    ) implements DomainEvent {
        public ComplianceStatusChanged(String tenantId, String supplierId, String previousStatus,
                                       String newStatus, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Supplier", supplierId,
                 null, null, actorId, Instant.now(), supplierId, previousStatus, newStatus);
        }
        @Override public String eventType() { return "COMPLIANCE_STATUS_CHANGED"; }
    }

    // --- Notification ---
    public record NotificationRequested(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String recipient,
        String notificationType,
        String templateName
    ) implements DomainEvent {
        public NotificationRequested(String tenantId, String notificationId, String recipient,
                                     String notificationType, String templateName, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Notification", notificationId,
                 null, null, actorId, Instant.now(), recipient, notificationType, templateName);
        }
        @Override public String eventType() { return "NOTIFICATION_REQUESTED"; }
    }

    public record NotificationDelivered(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt
    ) implements DomainEvent {
        public NotificationDelivered(String tenantId, String notificationId, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Notification", notificationId,
                 null, null, actorId, Instant.now());
        }
        @Override public String eventType() { return "NOTIFICATION_DELIVERED"; }
    }

    public record NotificationFailed(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String error
    ) implements DomainEvent {
        public NotificationFailed(String tenantId, String notificationId, String error, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Notification", notificationId,
                 null, null, actorId, Instant.now(), error);
        }
        @Override public String eventType() { return "NOTIFICATION_FAILED"; }
    }

    // --- Billing ---
    public record PlanChanged(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String previousPlanCode,
        String newPlanCode
    ) implements DomainEvent {
        public PlanChanged(String tenantId, String subscriptionId, String previousPlanCode,
                           String newPlanCode, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "Subscription", subscriptionId,
                 null, null, actorId, Instant.now(), previousPlanCode, newPlanCode);
        }
        @Override public String eventType() { return "PLAN_CHANGED"; }
    }

    public record QuotaExceeded(
        String eventId,
        int eventVersion,
        String tenantId,
        String aggregateType,
        String aggregateId,
        String correlationId,
        String causationId,
        String actorId,
        Instant occurredAt,
        String metric,
        long currentValue,
        long limitValue
    ) implements DomainEvent {
        public QuotaExceeded(String tenantId, String usageCounterId, String metric,
                             long currentValue, long limitValue, String actorId) {
            this(UUID.randomUUID().toString(), 1, tenantId, "UsageCounter", usageCounterId,
                 null, null, actorId, Instant.now(), metric, currentValue, limitValue);
        }
        @Override public String eventType() { return "QUOTA_EXCEEDED"; }
    }
}
