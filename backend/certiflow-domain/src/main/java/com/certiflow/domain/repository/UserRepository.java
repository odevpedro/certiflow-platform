package com.certiflow.domain.repository;

import com.certiflow.domain.entity.User;

import java.util.List;
import java.util.Optional;

public interface UserRepository {
    User save(User user);
    Optional<User> findById(String id);
    Optional<User> findByEmail(String tenantId, String email);
    List<User> listByTenant(String tenantId);
    List<User> listBySupplier(String supplierId);
    long countByTenant(String tenantId);
}
