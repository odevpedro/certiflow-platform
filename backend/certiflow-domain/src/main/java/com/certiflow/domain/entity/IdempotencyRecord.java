package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;

public class IdempotencyRecord {

    public enum Status {
        IN_PROGRESS, COMPLETED, FAILED
    }

    private String idempotencyKey;
    private String responseHash;
    private Status status;
    private Long expiresAt;
    private Instant createdAt;

    public IdempotencyRecord() {
        this.status = Status.IN_PROGRESS;
    }

    public IdempotencyRecord(String idempotencyKey, Long expiresAt) {
        this.idempotencyKey = idempotencyKey;
        this.status = Status.IN_PROGRESS;
        this.expiresAt = expiresAt;
        this.createdAt = Instant.now();
    }

    public IdempotencyRecord(String idempotencyKey, String responseHash, Status status,
                             Long expiresAt, Instant createdAt) {
        this.idempotencyKey = idempotencyKey;
        this.responseHash = responseHash;
        this.status = status;
        this.expiresAt = expiresAt;
        this.createdAt = createdAt;
    }

    public void complete(String responseHash) {
        this.responseHash = responseHash;
        this.status = Status.COMPLETED;
    }

    public void fail() {
        this.status = Status.FAILED;
    }

    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public String getResponseHash() { return responseHash; }
    public void setResponseHash(String responseHash) { this.responseHash = responseHash; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public Long getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Long expiresAt) { this.expiresAt = expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }

    public boolean isExpired() {
        return expiresAt != null && System.currentTimeMillis() / 1000 > expiresAt;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        IdempotencyRecord that = (IdempotencyRecord) o;
        return Objects.equals(idempotencyKey, that.idempotencyKey);
    }

    @Override
    public int hashCode() {
        return Objects.hash(idempotencyKey);
    }

    @Override
    public String toString() {
        return "IdempotencyRecord{key='" + idempotencyKey + "', status=" + status + "}";
    }
}
