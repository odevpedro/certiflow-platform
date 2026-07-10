package com.certiflow.domain.repository;

import com.certiflow.domain.entity.ComplianceSnapshot;

import java.util.List;
import java.util.Optional;

public interface ComplianceSnapshotRepository {
    ComplianceSnapshot save(ComplianceSnapshot snapshot);
    Optional<ComplianceSnapshot> findLatestBySupplier(String supplierId);
    List<ComplianceSnapshot> listByTenant(String tenantId);
}
