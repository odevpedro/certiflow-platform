package com.certiflow.domain.repository;

import com.certiflow.domain.entity.ReviewTask;
import com.certiflow.domain.enumeration.ReviewTaskStatus;

import java.util.List;
import java.util.Optional;

public interface ReviewTaskRepository {
    ReviewTask save(ReviewTask task);
    Optional<ReviewTask> findById(String id);
    List<ReviewTask> listByTenant(String tenantId);
    List<ReviewTask> listByAssignee(String assigneeId);
    List<ReviewTask> listByStatus(String tenantId, ReviewTaskStatus status);
    long countPending(String tenantId);
}
