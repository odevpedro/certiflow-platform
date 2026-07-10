package com.certiflow.domain.repository;

import com.certiflow.domain.entity.AuditEvent;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AuditEventRepository {
    AuditEvent save(AuditEvent event);
    Optional<AuditEvent> findById(String id);
    List<AuditEvent> listByTenant(String tenantId, int page, int size,
                                  Instant startDate, Instant endDate, String eventType);
}
