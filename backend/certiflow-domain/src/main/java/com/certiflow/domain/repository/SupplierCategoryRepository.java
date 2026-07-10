package com.certiflow.domain.repository;

import com.certiflow.domain.entity.SupplierCategory;

import java.util.List;
import java.util.Optional;

public interface SupplierCategoryRepository {
    SupplierCategory save(SupplierCategory category);
    Optional<SupplierCategory> findById(String id);
    List<SupplierCategory> listByTenant(String tenantId);
    void delete(SupplierCategory category);
}
