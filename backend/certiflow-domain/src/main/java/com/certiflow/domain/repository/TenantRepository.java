package com.certiflow.domain.repository;

import com.certiflow.domain.entity.Tenant;

import java.util.Optional;

public interface TenantRepository {
    Tenant save(Tenant tenant);
    Optional<Tenant> findById(String id);
    Optional<Tenant> findByDocumentNumber(String documentNumber);
    void delete(Tenant tenant);
}
