package com.certiflow.application.service;

import com.certiflow.domain.entity.AuditEvent;
import com.certiflow.domain.repository.AuditEventRepository;
import com.certiflow.shared.exception.NotFoundException;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.time.Instant;
import java.util.List;

@ApplicationScoped
public class AuditService {

    private final AuditEventRepository auditEventRepository;

    @Inject
    public AuditService(AuditEventRepository auditEventRepository) {
        this.auditEventRepository = auditEventRepository;
    }

    public AuditEvent recordEvent(String tenantId, String eventType, String action, String actorId,
                                   String actorEmail, String targetId, String targetType) {
        AuditEvent event = new AuditEvent(tenantId, eventType, action, actorId, actorEmail);
        event.setTargetId(targetId);
        event.setTargetType(targetType);
        event.setOccurredAt(Instant.now());
        event.setCreatedAt(Instant.now());
        return auditEventRepository.save(event);
    }

    public AuditEvent recordEvent(String tenantId, String eventType, String action, String actorId,
                                   String actorEmail, String targetId, String targetType,
                                   java.util.Map<String, Object> details) {
        AuditEvent event = new AuditEvent(tenantId, eventType, action, actorId, actorEmail);
        event.setTargetId(targetId);
        event.setTargetType(targetType);
        event.setDetails(details);
        event.setOccurredAt(Instant.now());
        event.setCreatedAt(Instant.now());
        return auditEventRepository.save(event);
    }

    public List<AuditEvent> listEvents(String tenantId) {
        return auditEventRepository.findByTenantId(tenantId);
    }

    public List<AuditEvent> listEventsByDateRange(String tenantId, Instant from, Instant to) {
        return auditEventRepository.findByTenantIdAndDateRange(tenantId, from, to);
    }

    public AuditEvent getEvent(String eventId) {
        return auditEventRepository.findById(eventId)
            .orElseThrow(() -> new NotFoundException("AuditEvent", eventId));
    }
}
