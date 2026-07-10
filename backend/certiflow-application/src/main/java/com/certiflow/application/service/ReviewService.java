package com.certiflow.application.service;

import com.certiflow.application.port.EventPublisher;
import com.certiflow.domain.entity.Document;
import com.certiflow.domain.entity.ReviewDecision;
import com.certiflow.domain.entity.ReviewTask;
import com.certiflow.domain.enumeration.DocumentStatus;
import com.certiflow.domain.enumeration.ReviewTaskStatus;
import com.certiflow.domain.event.DomainEventEnvelope;
import com.certiflow.domain.repository.DocumentRepository;
import com.certiflow.domain.repository.ReviewTaskRepository;
import com.certiflow.shared.exception.ConflictException;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.Instant;
import java.util.List;

@ApplicationScoped
public class ReviewService {

    private final ReviewTaskRepository reviewTaskRepository;
    private final DocumentRepository documentRepository;
    private final EventPublisher eventPublisher;

    @Inject
    public ReviewService(ReviewTaskRepository reviewTaskRepository,
                         DocumentRepository documentRepository,
                         EventPublisher eventPublisher) {
        this.reviewTaskRepository = reviewTaskRepository;
        this.documentRepository = documentRepository;
        this.eventPublisher = eventPublisher;
    }

    public List<ReviewTask> listTasks(String tenantId) {
        return reviewTaskRepository.findByTenantId(tenantId);
    }

    public List<ReviewTask> listTasksByStatus(String tenantId, ReviewTaskStatus status) {
        return reviewTaskRepository.findByTenantIdAndStatus(tenantId, status);
    }

    public ReviewTask getTask(String taskId) {
        return reviewTaskRepository.findById(taskId)
            .orElseThrow(() -> new NotFoundException("ReviewTask", taskId));
    }

    @Transactional
    public ReviewTask assignTask(String taskId, String assigneeId, String assignedBy) {
        ReviewTask task = getTask(taskId);
        if (task.getStatus() != ReviewTaskStatus.OPEN && task.getStatus() != ReviewTaskStatus.ASSIGNED) {
            throw new ConflictException("Task is not open for assignment");
        }
        task.setAssignedTo(assigneeId);
        task.setAssignedBy(assignedBy);
        task.setAssignedAt(Instant.now());
        task.changeStatus(ReviewTaskStatus.ASSIGNED);
        task.setUpdatedAt(Instant.now());
        task.setUpdatedBy(assignedBy);
        reviewTaskRepository.save(task);

        eventPublisher.publish(new DomainEventEnvelope(
            "REVIEW_TASK_ASSIGNED", "com.certiflow", "ReviewTask", taskId,
            task.getTenantId(), assignedBy,
            "{\"taskId\":\"" + taskId + "\",\"assignee\":\"" + assigneeId + "\"}"
        ));

        return task;
    }

    @Transactional
    public ReviewTask approveDocument(String taskId, String reviewerId) {
        ReviewTask task = getTask(taskId);
        if (task.getStatus() != ReviewTaskStatus.ASSIGNED && task.getStatus() != ReviewTaskStatus.IN_REVIEW) {
            throw new ConflictException("Task must be assigned or in review to approve");
        }
        if (!reviewerId.equals(task.getAssignedTo())) {
            throw new ConflictException("Task is not assigned to this user");
        }

        task.changeStatus(ReviewTaskStatus.IN_REVIEW);
        ReviewDecision decision = ReviewDecision.approve(reviewerId, Instant.now());
        task.setDecision(decision);
        task.changeStatus(ReviewTaskStatus.APPROVED);
        task.setCompletedAt(Instant.now());
        task.setUpdatedAt(Instant.now());
        task.setUpdatedBy(reviewerId);
        reviewTaskRepository.save(task);

        Document document = documentRepository.findById(task.getDocumentId())
            .orElseThrow(() -> new NotFoundException("Document", task.getDocumentId()));
        document.changeStatus(DocumentStatus.APPROVED);
        document.setReviewedAt(Instant.now());
        document.setReviewedBy(reviewerId);
        documentRepository.save(document);

        eventPublisher.publish(new DomainEventEnvelope(
            "DOCUMENT_APPROVED", "com.certiflow", "Document", task.getDocumentId(),
            task.getTenantId(), reviewerId,
            "{\"documentId\":\"" + task.getDocumentId() + "\",\"taskId\":\"" + taskId + "\"}"
        ));

        return task;
    }

    @Transactional
    public ReviewTask rejectDocument(String taskId, String reason, String reviewerId) {
        ReviewTask task = getTask(taskId);
        if (task.getStatus() != ReviewTaskStatus.ASSIGNED && task.getStatus() != ReviewTaskStatus.IN_REVIEW) {
            throw new ConflictException("Task must be assigned or in review to reject");
        }
        if (!reviewerId.equals(task.getAssignedTo())) {
            throw new ConflictException("Task is not assigned to this user");
        }

        task.changeStatus(ReviewTaskStatus.IN_REVIEW);
        ReviewDecision decision = ReviewDecision.reject(reason, reviewerId, Instant.now());
        task.setDecision(decision);
        task.changeStatus(ReviewTaskStatus.REJECTED);
        task.setCompletedAt(Instant.now());
        task.setUpdatedAt(Instant.now());
        task.setUpdatedBy(reviewerId);
        reviewTaskRepository.save(task);

        Document document = documentRepository.findById(task.getDocumentId())
            .orElseThrow(() -> new NotFoundException("Document", task.getDocumentId()));
        document.changeStatus(DocumentStatus.REJECTED);
        document.setRejectionReason(reason);
        document.setReviewedAt(Instant.now());
        document.setReviewedBy(reviewerId);
        documentRepository.save(document);

        eventPublisher.publish(new DomainEventEnvelope(
            "DOCUMENT_REJECTED", "com.certiflow", "Document", task.getDocumentId(),
            task.getTenantId(), reviewerId,
            "{\"documentId\":\"" + task.getDocumentId() + "\",\"taskId\":\"" + taskId + "\",\"reason\":\"" + reason + "\"}"
        ));

        return task;
    }
}
