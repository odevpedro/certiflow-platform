package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.RoleType;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class UserInvitation {

    public enum Status {
        PENDING, ACCEPTED, EXPIRED, CANCELLED
    }

    private String id;
    private String tenantId;
    private String email;
    private String invitedBy;
    private RoleType role;
    private String token;
    private Status status;
    private Instant expiresAt;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public UserInvitation() {
        this.id = UUID.randomUUID().toString();
        this.token = UUID.randomUUID().toString();
        this.status = Status.PENDING;
        this.version = 0;
    }

    public UserInvitation(String tenantId, String email, String invitedBy, RoleType role, Instant expiresAt) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.email = email;
        this.invitedBy = invitedBy;
        this.role = role;
        this.token = UUID.randomUUID().toString();
        this.status = Status.PENDING;
        this.expiresAt = expiresAt;
        this.createdBy = invitedBy;
        this.updatedBy = invitedBy;
        this.version = 0;
    }

    public UserInvitation(String id, String tenantId, String email, String invitedBy, RoleType role,
                          String token, Status status, Instant expiresAt, Instant createdAt,
                          String createdBy, Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.email = email;
        this.invitedBy = invitedBy;
        this.role = role;
        this.token = token;
        this.status = status;
        this.expiresAt = expiresAt;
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
    public String getInvitedBy() { return invitedBy; }
    public void setInvitedBy(String invitedBy) { this.invitedBy = invitedBy; }
    public RoleType getRole() { return role; }
    public void setRole(RoleType role) { this.role = role; }
    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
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

    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UserInvitation that = (UserInvitation) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "UserInvitation{id='" + id + "', email='" + email + "', status=" + status + "}";
    }
}
