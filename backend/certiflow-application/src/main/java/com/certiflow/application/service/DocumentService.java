package com.certiflow.application.service;

import com.certiflow.application.port.DocumentStorage;
import com.certiflow.application.port.EventPublisher;
import com.certiflow.domain.entity.Document;
import com.certiflow.domain.entity.Subscription;
import com.certiflow.domain.entity.UsageCounter;
import com.certiflow.domain.enumeration.DocumentStatus;
import com.certiflow.domain.event.DomainEventEnvelope;
import com.certiflow.domain.repository.DocumentRepository;
import com.certiflow.domain.repository.SubscriptionRepository;
import com.certiflow.domain.repository.UsageCounterRepository;
import com.certiflow.shared.exception.ConflictException;
import com.certiflow.shared.exception.ForbiddenException;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.net.URL;
import java.time.Instant;
import java.util.List;
import java.util.Map;

@ApplicationScoped
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final SubscriptionRepository subscriptionRepository;
    private final UsageCounterRepository usageCounterRepository;
    private final DocumentStorage documentStorage;
    private final EventPublisher eventPublisher;

    @Inject
    public DocumentService(DocumentRepository documentRepository,
                           SubscriptionRepository subscriptionRepository,
                           UsageCounterRepository usageCounterRepository,
                           DocumentStorage documentStorage,
                           EventPublisher eventPublisher) {
        this.documentRepository = documentRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.usageCounterRepository = usageCounterRepository;
        this.documentStorage = documentStorage;
        this.eventPublisher = eventPublisher;
    }

    public URL requestUploadUrl(RequestUploadCommand command) {
        Subscription subscription = subscriptionRepository.findByTenantId(command.tenantId())
            .orElseThrow(() -> new NotFoundException("Subscription for tenant", command.tenantId()));

        long docCount = documentRepository.countByTenantId(command.tenantId());
        if (subscription.getMaxDocuments() > 0 && docCount >= subscription.getMaxDocuments()) {
            throw ForbiddenException.missingPermission("Document limit reached for this plan");
        }

        Document document = new Document(
            command.tenantId(),
            command.supplierId(),
            command.requirementId(),
            command.categoryId(),
            command.filename(),
            command.requestedBy()
        );
        document.setCreatedAt(Instant.now());
        document.setUpdatedAt(Instant.now());
        documentRepository.save(document);

        URL uploadUrl = documentStorage.generatePresignedUploadUrl(
            command.tenantId(), command.supplierId(), document.getId(),
            document.getCurrentVersion(), command.filename(),
            command.contentType(), command.maxSize()
        );

        eventPublisher.publish(new DomainEventEnvelope(
            "UPLOAD_URL_REQUESTED", "com.certiflow", "Document", document.getId(),
            command.tenantId(), command.requestedBy(),
            "{\"documentId\":\"" + document.getId() + "\",\"filename\":\"" + command.filename() + "\"}"
        ));

        return uploadUrl;
    }

    @Transactional
    public Document confirmUpload(String documentId, String tenantId) {
        Document document = findById(documentId);
        if (document.getStatus() != DocumentStatus.AWAITING_UPLOAD) {
            throw new ConflictException("Document is not in AWAITING_UPLOAD status");
        }

        document.changeStatus(DocumentStatus.UPLOADED);
        document.setUploadedAt(Instant.now());
        document.setUpdatedAt(Instant.now());
        document.setS3Key(buildS3Key(tenantId, document.getSupplierId(), documentId, document.getCurrentVersion(), document.getFilename()));
        documentRepository.save(document);

        incrementUsageCounter(tenantId, UsageCounter.MetricType.DOCUMENTS_UPLOADED);

        eventPublisher.publish(new DomainEventEnvelope(
            "DOCUMENT_UPLOADED", "com.certiflow", "Document", documentId,
            tenantId, "system",
            "{\"documentId\":\"" + documentId + "\",\"supplierId\":\"" + document.getSupplierId() + "\"}"
        ));

        return document;
    }

    public Document getDocument(String documentId) {
        return findById(documentId);
    }

    public URL getDownloadUrl(String documentId, int expirationMinutes) {
        Document document = findById(documentId);
        if (document.getS3Key() == null || document.getS3Key().isBlank()) {
            throw new NotFoundException("Document has no file uploaded yet");
        }
        return documentStorage.generatePresignedDownloadUrl(document.getS3Key(), expirationMinutes);
    }

    public List<Document> listVersions(String documentId) {
        Document document = findById(documentId);
        return documentRepository.findBySupplierId(document.getSupplierId()).stream()
            .filter(d -> d.getRequirementId().equals(document.getRequirementId()))
            .toList();
    }

    @Transactional
    public Document replaceDocument(String documentId, ReplaceDocumentCommand command) {
        Document existing = findById(documentId);
        existing.changeStatus(DocumentStatus.REPLACED);
        existing.setUpdatedAt(Instant.now());
        documentRepository.save(existing);

        Document newVersion = new Document(
            existing.getTenantId(),
            existing.getSupplierId(),
            existing.getRequirementId(),
            existing.getCategoryId(),
            command.filename(),
            command.requestedBy()
        );
        newVersion.setCurrentVersion(existing.getCurrentVersion() + 1);
        newVersion.setCreatedAt(Instant.now());
        newVersion.setUpdatedAt(Instant.now());
        documentRepository.save(newVersion);

        return newVersion;
    }

    public List<Document> listDocuments(String supplierId) {
        return documentRepository.findBySupplierId(supplierId);
    }

    public List<Document> listDocumentsByTenant(String tenantId) {
        return documentRepository.findByTenantId(tenantId);
    }

    private Document findById(String documentId) {
        return documentRepository.findById(documentId)
            .orElseThrow(() -> new NotFoundException("Document", documentId));
    }

    private void incrementUsageCounter(String tenantId, UsageCounter.MetricType metricType) {
        String periodKey = java.time.YearMonth.now().toString();
        UsageCounter counter = usageCounterRepository
            .findByTenantIdAndMetricTypeAndPeriodKey(tenantId, metricType, periodKey)
            .orElseGet(() -> {
                UsageCounter newCounter = new UsageCounter(tenantId, metricType, -1, "MONTHLY", periodKey);
                newCounter.setCreatedAt(Instant.now());
                return newCounter;
            });
        counter.increment(1);
        usageCounterRepository.save(counter);
    }

    private String buildS3Key(String tenantId, String supplierId, String documentId, int version, String filename) {
        return "tenants/" + tenantId + "/suppliers/" + supplierId + "/documents/" + documentId + "/v" + version + "/" + filename;
    }

    public record RequestUploadCommand(
        String tenantId, String supplierId, String requirementId, String categoryId,
        String filename, String contentType, long maxSize, String requestedBy
    ) {}

    public record ReplaceDocumentCommand(String filename, String requestedBy) {}
}
