package com.certiflow.domain.repository;

import com.certiflow.domain.entity.Subscription;

import java.util.Optional;

public interface SubscriptionRepository {
    Optional<Subscription> findByTenantId(String tenantId);
    Subscription save(Subscription subscription);
}
