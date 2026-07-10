package com.certiflow.domain.repository;

import com.certiflow.domain.entity.DocumentRequirement;

import java.util.List;
import java.util.Optional;

public interface DocumentRequirementRepository {
    DocumentRequirement save(DocumentRequirement requirement);
    Optional<DocumentRequirement> findById(String id);
    List<DocumentRequirement> listByCategory(String categoryId);
    List<DocumentRequirement> listByTenant(String tenantId);
    void delete(DocumentRequirement requirement);
}
