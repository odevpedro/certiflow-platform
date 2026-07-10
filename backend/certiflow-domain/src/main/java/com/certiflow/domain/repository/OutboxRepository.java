package com.certiflow.domain.repository;

import com.certiflow.domain.entity.OutboxEvent;

import java.util.List;
import java.util.Optional;

public interface OutboxRepository {
    OutboxEvent save(OutboxEvent event);
    List<OutboxEvent> listPending(int limit);
    void markPublished(String id);
    void markFailed(String id, String error);
    Optional<OutboxEvent> findById(String id);
}
