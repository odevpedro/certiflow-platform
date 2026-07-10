package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class ComplianceRule {

    public enum RuleType {
        MANDATORY_DOCUMENTS, EXPIRATION, DOCUMENT_COUNT, CUSTOM
    }

    public enum Severity {
        WARNING, BLOCKING
    }

    private String id;
    private String tenantId;
    private String name;
    private String description;
    private RuleType ruleType;
    private Severity severity;
    private boolean isEnabled;
    private String configJson;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public ComplianceRule() {
        this.id = UUID.randomUUID().toString();
        this.isEnabled = true;
        this.version = 0;
    }

    public ComplianceRule(String tenantId, String name, String description, RuleType ruleType,
                          Severity severity, String configJson, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.name = name;
        this.description = description;
        this.ruleType = ruleType;
        this.severity = severity;
        this.isEnabled = true;
        this.configJson = configJson;
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public ComplianceRule(String id, String tenantId, String name, String description, RuleType ruleType,
                          Severity severity, boolean isEnabled, String configJson, Instant createdAt,
                          String createdBy, Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.name = name;
        this.description = description;
        this.ruleType = ruleType;
        this.severity = severity;
        this.isEnabled = isEnabled;
        this.configJson = configJson;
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
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public RuleType getRuleType() { return ruleType; }
    public void setRuleType(RuleType ruleType) { this.ruleType = ruleType; }
    public Severity getSeverity() { return severity; }
    public void setSeverity(Severity severity) { this.severity = severity; }
    public boolean isEnabled() { return isEnabled; }
    public void setEnabled(boolean enabled) { isEnabled = enabled; }
    public String getConfigJson() { return configJson; }
    public void setConfigJson(String configJson) { this.configJson = configJson; }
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
        ComplianceRule that = (ComplianceRule) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "ComplianceRule{id='" + id + "', name='" + name + "', type=" + ruleType + "}";
    }
}
