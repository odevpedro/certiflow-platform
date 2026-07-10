package com.certiflow.application.service;

import com.certiflow.domain.entity.ComplianceSnapshot;
import com.certiflow.domain.entity.Document;
import com.certiflow.domain.entity.ReviewTask;
import com.certiflow.domain.entity.Supplier;
import com.certiflow.domain.enumeration.DocumentStatus;
import com.certiflow.domain.enumeration.ReviewTaskStatus;
import com.certiflow.domain.enumeration.SupplierStatus;
import com.certiflow.domain.repository.ComplianceSnapshotRepository;
import com.certiflow.domain.repository.DocumentRepository;
import com.certiflow.domain.repository.ReviewTaskRepository;
import com.certiflow.domain.repository.SupplierRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Duration;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@ApplicationScoped
public class DashboardService {

    private final SupplierRepository supplierRepository;
    private final DocumentRepository documentRepository;
    private final ReviewTaskRepository reviewTaskRepository;
    private final ComplianceSnapshotRepository complianceSnapshotRepository;

    @Inject
    public DashboardService(SupplierRepository supplierRepository,
                            DocumentRepository documentRepository,
                            ReviewTaskRepository reviewTaskRepository,
                            ComplianceSnapshotRepository complianceSnapshotRepository) {
        this.supplierRepository = supplierRepository;
        this.documentRepository = documentRepository;
        this.reviewTaskRepository = reviewTaskRepository;
        this.complianceSnapshotRepository = complianceSnapshotRepository;
    }

    public Map<String, Object> getSummary(String tenantId) {
        List<Supplier> suppliers = supplierRepository.findByTenantId(tenantId);
        List<Document> documents = documentRepository.findByTenantId(tenantId);
        List<ReviewTask> tasks = reviewTaskRepository.findByTenantId(tenantId);

        Map<String, Object> summary = new HashMap<>();
        summary.put("totalSuppliers", (long) suppliers.size());
        summary.put("activeSuppliers", suppliers.stream().filter(s -> s.getStatus() == SupplierStatus.APPROVED).count());
        summary.put("blockedSuppliers", suppliers.stream().filter(s -> s.getStatus() == SupplierStatus.BLOCKED).count());
        summary.put("totalDocuments", (long) documents.size());
        summary.put("pendingReviewDocuments", documents.stream().filter(d -> d.getStatus() == DocumentStatus.PENDING_REVIEW).count());
        summary.put("approvedDocuments", documents.stream().filter(d -> d.getStatus() == DocumentStatus.APPROVED).count());
        summary.put("expiredDocuments", documents.stream().filter(d -> d.getStatus() == DocumentStatus.EXPIRED).count());
        summary.put("openReviewTasks", tasks.stream().filter(t -> t.getStatus() == ReviewTaskStatus.OPEN).count());
        summary.put("assignedReviewTasks", tasks.stream().filter(t -> t.getStatus() == ReviewTaskStatus.ASSIGNED).count());
        summary.put("completedReviewTasks", tasks.stream().filter(t -> t.getStatus() == ReviewTaskStatus.APPROVED || t.getStatus() == ReviewTaskStatus.REJECTED).count());
        return summary;
    }

    public Map<String, Object> getComplianceOverview(String tenantId) {
        List<Supplier> suppliers = supplierRepository.findByTenantId(tenantId);
        Map<String, Object> compliance = new HashMap<>();
        compliance.put("compliant", suppliers.stream().filter(s -> s.getComplianceStatus() == com.certiflow.domain.enumeration.ComplianceStatus.COMPLIANT).count());
        compliance.put("warning", suppliers.stream().filter(s -> s.getComplianceStatus() == com.certiflow.domain.enumeration.ComplianceStatus.WARNING).count());
        compliance.put("nonCompliant", suppliers.stream().filter(s -> s.getComplianceStatus() == com.certiflow.domain.enumeration.ComplianceStatus.NON_COMPLIANT).count());
        compliance.put("notEvaluated", suppliers.stream().filter(s -> s.getComplianceStatus() == com.certiflow.domain.enumeration.ComplianceStatus.NOT_EVALUATED).count());

        Map<String, Object> result = new HashMap<>();
        result.put("overview", compliance);
        result.put("totalSuppliers", (long) suppliers.size());
        return result;
    }

    public List<Map<String, Object>> getExpirations(String tenantId) {
        Instant now = Instant.now();
        Instant next30Days = now.plus(Duration.ofDays(30));

        List<Document> expiringDocuments = documentRepository.findExpiringDocuments(now, next30Days);
        return expiringDocuments.stream().map(doc -> {
            Map<String, Object> entry = new HashMap<>();
            entry.put("documentId", doc.getId());
            entry.put("filename", doc.getFilename());
            entry.put("supplierId", doc.getSupplierId());
            entry.put("expiresAt", doc.getExpiresAt() != null ? doc.getExpiresAt().toString() : null);
            entry.put("status", doc.getStatus().name());
            return entry;
        }).collect(Collectors.toList());
    }

    public Map<String, Object> getReviewPerformance(String tenantId) {
        List<ReviewTask> tasks = reviewTaskRepository.findByTenantId(tenantId);
        List<ReviewTask> completedTasks = tasks.stream()
            .filter(t -> t.getCompletedAt() != null && t.getAssignedAt() != null)
            .toList();

        double avgCompletionHours = completedTasks.stream()
            .mapToLong(t -> Duration.between(t.getAssignedAt(), t.getCompletedAt()).toHours())
            .average()
            .orElse(0.0);

        Map<String, Object> performance = new HashMap<>();
        performance.put("totalTasks", (long) tasks.size());
        performance.put("completedTasks", (long) completedTasks.size());
        performance.put("averageCompletionTimeHours", avgCompletionHours);
        performance.put("approvedTasks", tasks.stream().filter(t -> t.getStatus() == ReviewTaskStatus.APPROVED).count());
        performance.put("rejectedTasks", tasks.stream().filter(t -> t.getStatus() == ReviewTaskStatus.REJECTED).count());
        performance.put("openTasks", tasks.stream().filter(t -> t.getStatus() == ReviewTaskStatus.OPEN).count());
        performance.put("assignedTasks", tasks.stream().filter(t -> t.getStatus() == ReviewTaskStatus.ASSIGNED).count());
        return performance;
    }
}
