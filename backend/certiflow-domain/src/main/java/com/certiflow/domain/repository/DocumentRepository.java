package com.certiflow.domain.repository;

import com.certiflow.domain.entity.SupplierDocument;
import com.certiflow.domain.enumeration.DocumentStatus;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    SupplierDocument save(SupplierDocument document);
    Optional<SupplierDocument> findById(String id);
    List<SupplierDocument> listBySupplier(String supplierId);
    List<SupplierDocument> listByTenant(String tenantId);
    List<SupplierDocument> listExpiringSoon(String tenantId, int withinDays);
    List<SupplierDocument> listExpired(String tenantId);
    long countByTenant(String tenantId);
    long countByStatus(String tenantId, DocumentStatus status);
}
