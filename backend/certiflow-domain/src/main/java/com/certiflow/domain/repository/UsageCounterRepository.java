package com.certiflow.domain.repository;

import com.certiflow.domain.entity.UsageCounter;

import java.util.List;
import java.util.Optional;

public interface UsageCounterRepository {
    UsageCounter increment(String tenantId, int year, int month, String metric, long amount, long limitValue);
    Optional<UsageCounter> getCurrentUsage(String tenantId, int year, int month, String metric);
    List<UsageCounter> listByTenantAndPeriod(String tenantId, int year, int month);
}
