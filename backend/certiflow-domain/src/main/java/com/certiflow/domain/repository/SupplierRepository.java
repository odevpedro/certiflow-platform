package com.certiflow.domain.repository;

import com.certiflow.domain.entity.Supplier;
import com.certiflow.domain.enumeration.SupplierStatus;

import java.util.List;
import java.util.Optional;

public interface SupplierRepository {
    Supplier save(Supplier supplier);
    Optional<Supplier> findById(String id);
    List<Supplier> listByTenant(String tenantId, int page, int size, SupplierStatus statusFilter);
    List<Supplier> listByCategory(String categoryId);
    long countByTenant(String tenantId);
    long countByStatus(String tenantId, SupplierStatus status);
}
