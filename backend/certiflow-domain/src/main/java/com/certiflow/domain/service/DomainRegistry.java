package com.certiflow.domain.service;

import com.certiflow.domain.repository.*;

public final class DomainRegistry {

    private static DomainRegistry instance;

    private TenantRepository tenantRepository;
    private UserRepository userRepository;
    private SupplierRepository supplierRepository;
    private DocumentRepository documentRepository;
    private ReviewTaskRepository reviewTaskRepository;
    private NotificationRepository notificationRepository;
    private AuditEventRepository auditEventRepository;
    private SubscriptionRepository subscriptionRepository;
    private UsageCounterRepository usageCounterRepository;
    private OutboxRepository outboxRepository;
    private SupplierCategoryRepository supplierCategoryRepository;
    private DocumentRequirementRepository documentRequirementRepository;
    private ComplianceSnapshotRepository complianceSnapshotRepository;
    private IdempotencyRepository idempotencyRepository;
    private PlanRepository planRepository;

    private DomainRegistry() {}

    public static synchronized DomainRegistry getInstance() {
        if (instance == null) {
            instance = new DomainRegistry();
        }
        return instance;
    }

    public static void reset() {
        instance = null;
    }

    // --- Tenant ---
    public static TenantRepository tenantRepository() {
        return getInstance().tenantRepository;
    }

    public static void setTenantRepository(TenantRepository tenantRepository) {
        getInstance().tenantRepository = tenantRepository;
    }

    // --- User ---
    public static UserRepository userRepository() {
        return getInstance().userRepository;
    }

    public static void setUserRepository(UserRepository userRepository) {
        getInstance().userRepository = userRepository;
    }

    // --- Supplier ---
    public static SupplierRepository supplierRepository() {
        return getInstance().supplierRepository;
    }

    public static void setSupplierRepository(SupplierRepository supplierRepository) {
        getInstance().supplierRepository = supplierRepository;
    }

    // --- Document ---
    public static DocumentRepository documentRepository() {
        return getInstance().documentRepository;
    }

    public static void setDocumentRepository(DocumentRepository documentRepository) {
        getInstance().documentRepository = documentRepository;
    }

    // --- Review Task ---
    public static ReviewTaskRepository reviewTaskRepository() {
        return getInstance().reviewTaskRepository;
    }

    public static void setReviewTaskRepository(ReviewTaskRepository reviewTaskRepository) {
        getInstance().reviewTaskRepository = reviewTaskRepository;
    }

    // --- Notification ---
    public static NotificationRepository notificationRepository() {
        return getInstance().notificationRepository;
    }

    public static void setNotificationRepository(NotificationRepository notificationRepository) {
        getInstance().notificationRepository = notificationRepository;
    }

    // --- Audit Event ---
    public static AuditEventRepository auditEventRepository() {
        return getInstance().auditEventRepository;
    }

    public static void setAuditEventRepository(AuditEventRepository auditEventRepository) {
        getInstance().auditEventRepository = auditEventRepository;
    }

    // --- Subscription ---
    public static SubscriptionRepository subscriptionRepository() {
        return getInstance().subscriptionRepository;
    }

    public static void setSubscriptionRepository(SubscriptionRepository subscriptionRepository) {
        getInstance().subscriptionRepository = subscriptionRepository;
    }

    // --- Usage Counter ---
    public static UsageCounterRepository usageCounterRepository() {
        return getInstance().usageCounterRepository;
    }

    public static void setUsageCounterRepository(UsageCounterRepository usageCounterRepository) {
        getInstance().usageCounterRepository = usageCounterRepository;
    }

    // --- Outbox ---
    public static OutboxRepository outboxRepository() {
        return getInstance().outboxRepository;
    }

    public static void setOutboxRepository(OutboxRepository outboxRepository) {
        getInstance().outboxRepository = outboxRepository;
    }

    // --- Supplier Category ---
    public static SupplierCategoryRepository supplierCategoryRepository() {
        return getInstance().supplierCategoryRepository;
    }

    public static void setSupplierCategoryRepository(SupplierCategoryRepository supplierCategoryRepository) {
        getInstance().supplierCategoryRepository = supplierCategoryRepository;
    }

    // --- Document Requirement ---
    public static DocumentRequirementRepository documentRequirementRepository() {
        return getInstance().documentRequirementRepository;
    }

    public static void setDocumentRequirementRepository(DocumentRequirementRepository documentRequirementRepository) {
        getInstance().documentRequirementRepository = documentRequirementRepository;
    }

    // --- Compliance Snapshot ---
    public static ComplianceSnapshotRepository complianceSnapshotRepository() {
        return getInstance().complianceSnapshotRepository;
    }

    public static void setComplianceSnapshotRepository(ComplianceSnapshotRepository complianceSnapshotRepository) {
        getInstance().complianceSnapshotRepository = complianceSnapshotRepository;
    }

    // --- Idempotency ---
    public static IdempotencyRepository idempotencyRepository() {
        return getInstance().idempotencyRepository;
    }

    public static void setIdempotencyRepository(IdempotencyRepository idempotencyRepository) {
        getInstance().idempotencyRepository = idempotencyRepository;
    }

    // --- Plan ---
    public static PlanRepository planRepository() {
        return getInstance().planRepository;
    }

    public static void setPlanRepository(PlanRepository planRepository) {
        getInstance().planRepository = planRepository;
    }
}
