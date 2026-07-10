package com.certiflow.domain.repository;

import com.certiflow.domain.entity.Notification;

import java.util.List;
import java.util.Optional;

public interface NotificationRepository {
    Notification save(Notification notification);
    Optional<Notification> findById(String id);
    List<Notification> listPending();
    Optional<Notification> findByDeduplicationKey(String deduplicationKey);
    List<Notification> listByTenant(String tenantId);
}
