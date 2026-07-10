package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class DocumentRequirement {

    private String id;
    private String tenantId;
    private String categoryId;
    private String name;
    private String description;
    private boolean isRequired;
    private List<String> allowedContentTypes;
    private int maxFileSizeMB;
    private Integer validityDays;
    private boolean requiresValidation;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public DocumentRequirement() {
        this.id = UUID.randomUUID().toString();
        this.allowedContentTypes = new ArrayList<>(List.of("application/pdf", "image/jpeg", "image/png"));
        this.maxFileSizeMB = 10;
        this.version = 0;
    }

    public DocumentRequirement(String tenantId, String categoryId, String name, String description,
                               boolean isRequired, Integer validityDays, boolean requiresValidation, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
        this.isRequired = isRequired;
        this.allowedContentTypes = new ArrayList<>(List.of("application/pdf", "image/jpeg", "image/png"));
        this.maxFileSizeMB = 10;
        this.validityDays = validityDays;
        this.requiresValidation = requiresValidation;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public DocumentRequirement(String id, String tenantId, String categoryId, String name, String description,
                               boolean isRequired, List<String> allowedContentTypes, int maxFileSizeMB,
                               Integer validityDays, boolean requiresValidation, Instant createdAt,
                               String createdBy, Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.categoryId = categoryId;
        this.name = name;
        this.description = description;
        this.isRequired = isRequired;
        this.allowedContentTypes = allowedContentTypes;
        this.maxFileSizeMB = maxFileSizeMB;
        this.validityDays = validityDays;
        this.requiresValidation = requiresValidation;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
        this.version = version;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isRequired() { return isRequired; }
    public void setRequired(boolean required) { isRequired = required; }
    public List<String> getAllowedContentTypes() { return allowedContentTypes; }
    public void setAllowedContentTypes(List<String> allowedContentTypes) { this.allowedContentTypes = allowedContentTypes; }
    public int getMaxFileSizeMB() { return maxFileSizeMB; }
    public void setMaxFileSizeMB(int maxFileSizeMB) { this.maxFileSizeMB = maxFileSizeMB; }
    public Integer getValidityDays() { return validityDays; }
    public void setValidityDays(Integer validityDays) { this.validityDays = validityDays; }
    public boolean isRequiresValidation() { return requiresValidation; }
    public void setRequiresValidation(boolean requiresValidation) { this.requiresValidation = requiresValidation; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public String getUpdatedBy() { return updatedBy; }
    public void setUpdatedBy(String updatedBy) { this.updatedBy = updatedBy; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DocumentRequirement that = (DocumentRequirement) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "DocumentRequirement{id='" + id + "', name='" + name + "', required=" + isRequired + "}";
    }
}
