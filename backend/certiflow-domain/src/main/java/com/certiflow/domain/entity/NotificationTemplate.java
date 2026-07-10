package com.certiflow.domain.entity;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

public class NotificationTemplate {

    private String id;
    private String name;
    private String subject;
    private String htmlBody;
    private String textBody;
    private String tenantId;
    private Instant createdAt;
    private Instant updatedAt;

    public NotificationTemplate() {
        this.id = UUID.randomUUID().toString();
    }

    public NotificationTemplate(String name, String subject, String htmlBody, String textBody) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.subject = subject;
        this.htmlBody = htmlBody;
        this.textBody = textBody;
    }

    public NotificationTemplate(String id, String name, String subject, String htmlBody, String textBody,
                                String tenantId, Instant createdAt, Instant updatedAt) {
        this.id = id;
        this.name = name;
        this.subject = subject;
        this.htmlBody = htmlBody;
        this.textBody = textBody;
        this.tenantId = tenantId;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getSubject() { return subject; }
    public void setSubject(String subject) { this.subject = subject; }
    public String getHtmlBody() { return htmlBody; }
    public void setHtmlBody(String htmlBody) { this.htmlBody = htmlBody; }
    public String getTextBody() { return textBody; }
    public void setTextBody(String textBody) { this.textBody = textBody; }
    public String getTenantId() { return tenantId; }
    public void setTenantId(String tenantId) { this.tenantId = tenantId; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }

    public boolean isSystemWide() {
        return tenantId == null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NotificationTemplate that = (NotificationTemplate) o;
        return Objects.equals(id, that.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return "NotificationTemplate{id='" + id + "', name='" + name + "'}";
    }
}
