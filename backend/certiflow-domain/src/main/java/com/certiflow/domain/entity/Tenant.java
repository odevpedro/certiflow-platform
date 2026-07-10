package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class Tenant {

    public enum Status {
        ACTIVE, SUSPENDED, CANCELLED
    }

    private String id;
    private String name;
    private String legalName;
    private String documentNumber;
    private String email;
    private String phone;
    private Status status;
    private TenantSettings settings;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public Tenant() {
        this.id = UUID.randomUUID().toString();
        this.status = Status.ACTIVE;
        this.settings = TenantSettings.createDefault();
        this.version = 0;
    }

    public Tenant(String name, String legalName, String documentNumber, String email, String phone, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.legalName = legalName;
        this.documentNumber = documentNumber;
        this.email = email;
        this.phone = phone;
        this.status = Status.ACTIVE;
        this.settings = TenantSettings.createDefault();
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public Tenant(String id, String name, String legalName, String documentNumber, String email, String phone,
                  Status status, TenantSettings settings, Instant createdAt, String createdBy,
                  Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.name = name;
        this.legalName = legalName;
        this.documentNumber = documentNumber;
        this.email = email;
        this.phone = phone;
        this.status = status;
        this.settings = settings;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
        this.version = version;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getLegalName() { return legalName; }
    public void setLegalName(String legalName) { this.legalName = legalName; }
    public String getDocumentNumber() { return documentNumber; }
    public void setDocumentNumber(String documentNumber) { this.documentNumber = documentNumber; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public TenantSettings getSettings() { return settings; }
    public void setSettings(TenantSettings settings) { this.settings = settings; }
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
        Tenant tenant = (Tenant) o;
        return Objects.equals(id, tenant.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Tenant{id='" + id + "', name='" + name + "', documentNumber='" + documentNumber + "', status=" + status + "}";
    }
}
