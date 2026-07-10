package com.certiflow.domain.entity;

import com.certiflow.domain.enumeration.ComplianceStatus;
import com.certiflow.domain.enumeration.SupplierStatus;
import com.certiflow.domain.exception.SupplierStatusTransitionException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Supplier {

    private String id;
    private String tenantId;
    private String legalName;
    private String tradingName;
    private String documentNumber;
    private String email;
    private String phone;
    private String website;
    private SupplierStatus status;
    private String categoryId;
    private ComplianceStatus complianceStatus;
    private Instant blockedAt;
    private String blockedReason;
    private String street;
    private String number;
    private String complement;
    private String neighborhood;
    private String city;
    private String state;
    private String zipCode;
    private String country;
    private List<SupplierContact> contacts;
    private Instant createdAt;
    private String createdBy;
    private Instant updatedAt;
    private String updatedBy;
    private int version;

    public Supplier() {
        this.id = UUID.randomUUID().toString();
        this.status = SupplierStatus.INVITED;
        this.complianceStatus = ComplianceStatus.NOT_EVALUATED;
        this.contacts = new ArrayList<>();
        this.version = 0;
    }

    public Supplier(String tenantId, String legalName, String tradingName, String documentNumber,
                    String email, String createdBy) {
        this.id = UUID.randomUUID().toString();
        this.tenantId = tenantId;
        this.legalName = legalName;
        this.tradingName = tradingName;
        this.documentNumber = documentNumber;
        this.email = email;
        this.status = SupplierStatus.INVITED;
        this.complianceStatus = ComplianceStatus.NOT_EVALUATED;
        this.contacts = new ArrayList<>();
        this.createdBy = createdBy;
        this.updatedBy = createdBy;
        this.version = 0;
    }

    public Supplier(String id, String tenantId, String legalName, String tradingName, String documentNumber,
                    String email, String phone, String website, SupplierStatus status, String categoryId,
                    ComplianceStatus complianceStatus, Instant blockedAt, String blockedReason,
                    String street, String number, String complement, String neighborhood, String city,
                    String state, String zipCode, String country, List<SupplierContact> contacts,
                    Instant createdAt, String createdBy, Instant updatedAt, String updatedBy, int version) {
        this.id = id;
        this.tenantId = tenantId;
        this.legalName = legalName;
        this.tradingName = tradingName;
        this.documentNumber = documentNumber;
        this.email = email;
        this.phone = phone;
        this.website = website;
        this.status = status;
        this.categoryId = categoryId;
        this.complianceStatus = complianceStatus;
        this.blockedAt = blockedAt;
        this.blockedReason = blockedReason;
        this.street = street;
        this.number = number;
        this.complement = complement;
        this.neighborhood = neighborhood;
        this.city = city;
        this.state = state;
        this.zipCode = zipCode;
        this.country = country;
        this.contacts = contacts;
        this.createdAt = createdAt;
        this.createdBy = createdBy;
        this.updatedAt = updatedAt;
        this.updatedBy = updatedBy;
        this.version = version;
    }

    public void changeStatus(SupplierStatus newStatus) {
        if (!status.canTransitionTo(newStatus)) {
            throw new SupplierStatusTransitionException(status, newStatus);
        }
        if (newStatus == SupplierStatus.BLOCKED) {
            this.blockedAt = Instant.now();
        }
        if (status == SupplierStatus.BLOCKED && newStatus != SupplierStatus.BLOCKED) {
            this.blockedAt = null;
            this.blockedReason = null;
        }
        this.status = newStatus;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public String getLegalName() { return legalName; }
    public void setLegalName(String legalName) { this.legalName = legalName; }
    public String getTradingName() { return tradingName; }
    public void setTradingName(String tradingName) { this.tradingName = tradingName; }
    public String getDocumentNumber() { return documentNumber; }
    public void setDocumentNumber(String documentNumber) { this.documentNumber = documentNumber; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getWebsite() { return website; }
    public void setWebsite(String website) { this.website = website; }
    public SupplierStatus getStatus() { return status; }
    public void setStatus(SupplierStatus status) { this.status = status; }
    public String getCategoryId() { return categoryId; }
    public void setCategoryId(String categoryId) { this.categoryId = categoryId; }
    public ComplianceStatus getComplianceStatus() { return complianceStatus; }
    public void setComplianceStatus(ComplianceStatus complianceStatus) { this.complianceStatus = complianceStatus; }
    public Instant getBlockedAt() { return blockedAt; }
    public void setBlockedAt(Instant blockedAt) { this.blockedAt = blockedAt; }
    public String getBlockedReason() { return blockedReason; }
    public void setBlockedReason(String blockedReason) { this.blockedReason = blockedReason; }
    public String getStreet() { return street; }
    public void setStreet(String street) { this.street = street; }
    public String getNumber() { return number; }
    public void setNumber(String number) { this.number = number; }
    public String getComplement() { return complement; }
    public void setComplement(String complement) { this.complement = complement; }
    public String getNeighborhood() { return neighborhood; }
    public void setNeighborhood(String neighborhood) { this.neighborhood = neighborhood; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public String getState() { return state; }
    public void setState(String state) { this.state = state; }
    public String getZipCode() { return zipCode; }
    public void setZipCode(String zipCode) { this.zipCode = zipCode; }
    public String getCountry() { return country; }
    public void setCountry(String country) { this.country = country; }
    public List<SupplierContact> getContacts() { return contacts; }
    public void setContacts(List<SupplierContact> contacts) { this.contacts = contacts; }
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
        Supplier supplier = (Supplier) o;
        return Objects.equals(id, supplier.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "Supplier{id='" + id + "', legalName='" + legalName + "', documentNumber='" + documentNumber + "', status=" + status + "}";
    }
}
