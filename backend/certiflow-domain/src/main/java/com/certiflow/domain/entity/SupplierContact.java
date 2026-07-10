package com.certiflow.domain.entity;

import java.util.Objects;
import java.util.UUID;

public class SupplierContact {
    private String id;
    private String name;
    private String email;
    private String phone;
    private String position;
    private boolean isPrimary;

    public SupplierContact() {
        this.id = UUID.randomUUID().toString();
    }

    public SupplierContact(String name, String email, String phone, String position, boolean isPrimary) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.position = position;
        this.isPrimary = isPrimary;
    }

    public SupplierContact(String id, String name, String email, String phone, String position, boolean isPrimary) {
        this.id = id;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.position = position;
        this.isPrimary = isPrimary;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }
    public String getPosition() { return position; }
    public void setPosition(String position) { this.position = position; }
    public boolean isPrimary() { return isPrimary; }
    public void setPrimary(boolean primary) { isPrimary = primary; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        SupplierContact that = (SupplierContact) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "SupplierContact{id='" + id + "', name='" + name + "', email='" + email + "'}";
    }
}
