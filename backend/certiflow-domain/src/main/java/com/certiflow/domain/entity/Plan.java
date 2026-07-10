package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Plan {

    public enum Code {
        STARTER, PROFESSIONAL, ENTERPRISE
    }

    private String id;
    private String name;
    private Code code;
    private String description;
    private boolean isActive;
    private int maxInternalUsers;
    private int maxSuppliers;
    private int maxDocuments;
    private List<Feature> features;
    private Instant createdAt;
    private Instant updatedAt;

    public Plan() {
        this.id = UUID.randomUUID().toString();
        this.isActive = true;
        this.features = new ArrayList<>();
    }

    public Plan(String name, Code code, String description, int maxInternalUsers, int maxSuppliers, int maxDocuments) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.code = code;
        this.description = description;
        this.isActive = true;
        this.maxInternalUsers = maxInternalUsers;
        this.maxSuppliers = maxSuppliers;
        this.maxDocuments = maxDocuments;
        this.features = new ArrayList<>();
    }

    public Plan(String id, String name, Code code, String description, boolean isActive,
                int maxInternalUsers, int maxSuppliers, int maxDocuments, List<Feature> features,
                Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.name = name;
        this.code = code;
        this.description = description;
        this.isActive = isActive;
        this.maxInternalUsers = maxInternalUsers;
        this.maxSuppliers = maxSuppliers;
        this.maxDocuments = maxDocuments;
        this.features = features;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Code getCode() { return code; }
    public void setCode(Code code) { this.code = code; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }
    public int getMaxInternalUsers() { return maxInternalUsers; }
    public void setMaxInternalUsers(int maxInternalUsers) { this.maxInternalUsers = maxInternalUsers; }
    public int getMaxSuppliers() { return maxSuppliers; }
    public void setMaxSuppliers(int maxSuppliers) { this.maxSuppliers = maxSuppliers; }
    public int getMaxDocuments() { return maxDocuments; }
    public void setMaxDocuments(int maxDocuments) { this.maxDocuments = maxDocuments; }
    public List<Feature> getFeatures() { return features; }
    public void setFeatures(List<Feature> features) { this.features = features; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Plan plan = (Plan) o;
        return Objects.equals(id, plan.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Plan{id='" + id + "', name='" + name + "', code=" + code + "}";
    }
}
