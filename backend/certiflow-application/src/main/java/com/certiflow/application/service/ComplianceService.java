package com.certiflow.application.service;

import com.certiflow.domain.entity.ComplianceSnapshot;
import com.certiflow.domain.entity.Document;
import com.certiflow.domain.entity.DocumentRequirement;
import com.certiflow.domain.entity.Supplier;
import com.certiflow.domain.enumeration.ComplianceStatus;
import com.certiflow.domain.enumeration.DocumentStatus;
import com.certiflow.domain.repository.ComplianceSnapshotRepository;
import com.certiflow.domain.repository.DocumentRepository;
import com.certiflow.domain.repository.DocumentRequirementRepository;
import com.certiflow.domain.repository.SupplierRepository;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class ComplianceService {

    private final SupplierRepository supplierRepository;
    private final DocumentRepository documentRepository;
    private final DocumentRequirementRepository documentRequirementRepository;
    private final ComplianceSnapshotRepository complianceSnapshotRepository;

    @Inject
    public ComplianceService(SupplierRepository supplierRepository,
                             DocumentRepository documentRepository,
                             DocumentRequirementRepository documentRequirementRepository,
                             ComplianceSnapshotRepository complianceSnapshotRepository) {
        this.supplierRepository = supplierRepository;
        this.documentRepository = documentRepository;
        this.documentRequirementRepository = documentRequirementRepository;
        this.complianceSnapshotRepository = complianceSnapshotRepository;
    }

    @Transactional
    public ComplianceSnapshot recalculateCompliance(String supplierId) {
        Supplier supplier = supplierRepository.findById(supplierId)
            .orElseThrow(() -> new NotFoundException("Supplier", supplierId));

        String categoryId = supplier.getCategoryId();
        if (categoryId == null || categoryId.isBlank()) {
            throw new IllegalStateException("Supplier has no category assigned");
        }

        List<DocumentRequirement> requirements = documentRequirementRepository.findByCategoryId(categoryId);
        List<Document> documents = documentRepository.findBySupplierId(supplierId);

        int totalRequirements = requirements.size();
        int fulfilledRequirements = 0;
        int pendingRequirements = 0;
        int expiredRequirements = 0;
        int nonCompliantRequirements = 0;

        Map<String, Object> details = new HashMap<>();

        for (DocumentRequirement req : requirements) {
            List<Document> matchingDocs = documents.stream()
                .filter(d -> req.getId().equals(d.getRequirementId()))
                .toList();

            Map<String, Object> reqDetail = new HashMap<>();
            reqDetail.put("requirementName", req.getName());
            reqDetail.put("isRequired", req.isRequired());

            if (matchingDocs.isEmpty()) {
                if (req.isRequired()) {
                    pendingRequirements++;
                    reqDetail.put("status", "PENDING");
                } else {
                    fulfilledRequirements++;
                    reqDetail.put("status", "NOT_REQUIRED");
                }
            } else {
                Document latestDoc = matchingDocs.stream()
                    .max((a, b) -> a.getCreatedAt().compareTo(b.getCreatedAt()))
                    .orElse(null);

                if (latestDoc != null) {
                    DocumentStatus docStatus = latestDoc.getStatus();
                    reqDetail.put("documentId", latestDoc.getId());
                    reqDetail.put("documentStatus", docStatus.name());

                    switch (docStatus) {
                        case APPROVED -> {
                            if (latestDoc.getExpiresAt() != null && latestDoc.getExpiresAt().isBefore(Instant.now())) {
                                expiredRequirements++;
                                reqDetail.put("status", "EXPIRED");
                            } else {
                                fulfilledRequirements++;
                                reqDetail.put("status", "FULFILLED");
                            }
                        }
                        case REJECTED -> {
                            nonCompliantRequirements++;
                            reqDetail.put("status", "NON_COMPLIANT");
                        }
                        case EXPIRED -> {
                            expiredRequirements++;
                            reqDetail.put("status", "EXPIRED");
                        }
                        default -> {
                            pendingRequirements++;
                            reqDetail.put("status", "PENDING");
                        }
                    }
                } else {
                    pendingRequirements++;
                    reqDetail.put("status", "PENDING");
                }
            }
            details.put(req.getId(), reqDetail);
        }

        double score;
        ComplianceStatus status;
        if (totalRequirements == 0) {
            score = 100.0;
            status = ComplianceStatus.COMPLIANT;
        } else {
            score = ((double) fulfilledRequirements / totalRequirements) * 100.0;
            if (nonCompliantRequirements > 0) {
                status = ComplianceStatus.NON_COMPLIANT;
            } else if (expiredRequirements > 0) {
                status = ComplianceStatus.WARNING;
            } else if (fulfilledRequirements == totalRequirements) {
                status = ComplianceStatus.COMPLIANT;
            } else {
                status = ComplianceStatus.WARNING;
            }
        }

        ComplianceSnapshot snapshot = new ComplianceSnapshot(supplier.getTenantId(), supplierId);
        snapshot.setStatus(status);
        snapshot.setScore(Math.round(score * 100.0) / 100.0);
        snapshot.setTotalRequirements(totalRequirements);
        snapshot.setFulfilledRequirements(fulfilledRequirements);
        snapshot.setPendingRequirements(pendingRequirements);
        snapshot.setExpiredRequirements(expiredRequirements);
        snapshot.setNonCompliantRequirements(nonCompliantRequirements);
        snapshot.setDetails(details);
        snapshot.setCalculatedAt(Instant.now());
        snapshot.setCreatedAt(Instant.now());
        complianceSnapshotRepository.save(snapshot);

        supplier.setComplianceStatus(status);
        supplier.setUpdatedAt(Instant.now());
        supplierRepository.save(supplier);

        return snapshot;
    }
}
