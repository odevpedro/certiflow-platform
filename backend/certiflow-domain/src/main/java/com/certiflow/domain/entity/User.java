package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.RoleType;
import com.certiflow.domain.enumeration.UserStatus;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class User {

    private String id;
    private String tenantId;
    private String email;
    private String passwordHash;
    private String displayName;
    private UserStatus status;
    private List<RoleType> roles;
    private String supplierId;
    private Instant lastLoginAt;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public User() {
        this.id = UUID.randomUUID().toString();
        this.roles = new ArrayList<>();
        this.status = UserStatus.INVITED;
        this.version = 0;
    }

    public User(String tenantId, String email, String passwordHash, String displayName, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.status = UserStatus.INVITED;
        this.roles = new ArrayList<>();
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public User(String id, String tenantId, String email, String passwordHash, String displayName,
                UserStatus status, List<RoleType> roles, String supplierId, Instant lastLoginAt,
                Instant createdAt, String createdBy, Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.email = email;
        this.passwordHash = passwordHash;
        this.displayName = displayName;
        this.status = status;
        this.roles = roles;
        this.supplierId = supplierId;
        this.lastLoginAt = lastLoginAt;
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
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public UserStatus getStatus() { return status; }
    public void setStatus(UserStatus status) { this.status = status; }
    public List<RoleType> getRoles() { return roles; }
    public void setRoles(List<RoleType> roles) { this.roles = roles; }
    public void addRole(RoleType role) { if (roles == null) roles = new ArrayList<>(); roles.add(role); }
    public String getSupplierId() { return supplierId; }
    public void setSupplierId(String supplierId) { this.supplierId = supplierId; }
    public Instant getLastLoginAt() { return lastLoginAt; }
    public void setLastLoginAt(Instant lastLoginAt) { this.lastLoginAt = lastLoginAt; }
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
        User user = (User) o;
        return Objects.equals(id, user.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "User{id='" + id + "', email='" + email + "', displayName='" + displayName + "', status=" + status + "}";
    }
}
