package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;

public class UsageCounter {

    private String id;
    private String tenantId;
    private int year;
    private int month;
    private String metric;
    private long currentValue;
    private long limitValue;
    private Instant updatedAt;
    private int version;

    public UsageCounter() {
        this.version = 0;
    }

    public UsageCounter(String tenantId, int year, int month, String metric, long limitValue) {
        this.id = "TENANT#" + tenantId + "#USAGE#" + year + "#" + month + "#" + metric;
        this.tenantId = tenantId;
        this.year = year;
        this.month = month;
        this.metric = metric;
        this.currentValue = 0;
        this.limitValue = limitValue;
        this.version = 0;
    }

    public UsageCounter(String id, String tenantId, int year, int month, String metric,
                        long currentValue, long limitValue, Instant updatedAt, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.year = year;
        this.month = month;
        this.metric = metric;
        this.currentValue = currentValue;
        this.limitValue = limitValue;
        this.updatedAt = updatedAt;
        this.version = version;
    }

    public void increment(long amount) {
        this.currentValue += amount;
        this.updatedAt = Instant.now();
    }

    public boolean hasQuotaAvailable() {
        return this.currentValue < this.limitValue;
    }

    public long remaining() {
        return Math.max(0, this.limitValue - this.currentValue);
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public int getYear() { return year; }
    public void setYear(int year) { this.year = year; }
    public int getMonth() { return month; }
    public void setMonth(int month) { this.month = month; }
    public String getMetric() { return metric; }
    public void setMetric(String metric) { this.metric = metric; }
    public long getCurrentValue() { return currentValue; }
    public void setCurrentValue(long currentValue) { this.currentValue = currentValue; }
    public long getLimitValue() { return limitValue; }
    public void setLimitValue(long limitValue) { this.limitValue = limitValue; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UsageCounter that = (UsageCounter) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "UsageCounter{id='" + id + "', metric='" + metric + "', current=" + currentValue + "/" + limitValue + "}";
    }
}
