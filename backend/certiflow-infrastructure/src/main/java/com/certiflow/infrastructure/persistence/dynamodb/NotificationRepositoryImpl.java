package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.Notification;
import com.certiflow.domain.enumeration.NotificationType;
import com.certiflow.domain.repository.NotificationRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
public class NotificationRepositoryImpl extends DynamoDbRepository implements NotificationRepository {

    @Inject
    public NotificationRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public Notification save(Notification notification) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(notification.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.notificationSk(notification.getId())));
        item.put("entityType", AttributeValue.fromS("NOTIFICATION"));
        item.put("id", AttributeValue.fromS(notification.getId()));
        item.put("tenantId", AttributeValue.fromS(notification.getTenantId()));
        item.put("recipientId", AttributeValue.fromS(notification.getRecipientId()));
        item.put("recipientEmail", AttributeValue.fromS(notification.getRecipientEmail()));
        item.put("type", AttributeValue.fromS(notification.getType().name()));
        item.put("channel", AttributeValue.fromS(notification.getChannel().name()));
        item.put("status", AttributeValue.fromS(notification.getStatus().name()));
        item.put("subject", AttributeValue.fromS(notification.getSubject()));
        item.put("body", AttributeValue.fromS(notification.getBody()));
        item.put("scheduledAt", AttributeValue.fromS(notification.getScheduledAt() != null ? notification.getScheduledAt().toString() : ""));
        item.put("sentAt", AttributeValue.fromS(notification.getSentAt() != null ? notification.getSentAt().toString() : ""));
        item.put("readAt", AttributeValue.fromS(notification.getReadAt() != null ? notification.getReadAt().toString() : ""));
        item.put("retryCount", AttributeValue.fromN(String.valueOf(notification.getRetryCount())));
        item.put("maxRetries", AttributeValue.fromN(String.valueOf(notification.getMaxRetries())));
        item.put("createdAt", AttributeValue.fromS(notification.getCreatedAt() != null ? notification.getCreatedAt().toString() : ""));

        item.put(GSI7_PK, AttributeValue.fromS(notification.getStatus().name()));
        item.put(GSI7_SK, AttributeValue.fromS(notification.getScheduledAt() != null ? notification.getScheduledAt().toString() : ""));

        putItem(item);
        return notification;
    }

    @Override
    public Optional<Notification> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("NOTIFICATION")))
            .stream().findFirst().map(this::mapToNotification);
    }

    @Override
    public List<Notification> findByTenantId(String tenantId) {
        return query(DynamoDbKeyProvider.tenantPk(tenantId)).stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                return sk.startsWith("NOTIFICATION#");
            })
            .map(this::mapToNotification)
            .collect(Collectors.toList());
    }

    @Override
    public List<Notification> findByRecipientId(String recipientId) {
        return scanWithFilter("recipientId = :rid AND entityType = :et",
            Map.of(),
            Map.of(":rid", AttributeValue.fromS(recipientId), ":et", AttributeValue.fromS("NOTIFICATION")))
            .stream().map(this::mapToNotification).collect(Collectors.toList());
    }

    @Override
    public List<Notification> findByStatus(Notification.Status status) {
        return scanWithFilter("status = :st AND entityType = :et",
            Map.of(),
            Map.of(":st", AttributeValue.fromS(status.name()), ":et", AttributeValue.fromS("NOTIFICATION")))
            .stream().map(this::mapToNotification).collect(Collectors.toList());
    }

    @Override
    public List<Notification> findPendingBefore(Instant before) {
        return scanWithFilter("#status = :st AND scheduledAt <= :before AND entityType = :et",
            Map.of("#status", "status"),
            Map.of(":st", AttributeValue.fromS(Notification.Status.PENDING.name()),
                   ":before", AttributeValue.fromS(before.toString()),
                   ":et", AttributeValue.fromS("NOTIFICATION")))
            .stream().map(this::mapToNotification).collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        Notification notification = findById(id).orElse(null);
        if (notification != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(notification.getTenantId()),
                DynamoDbKeyProvider.notificationSk(id)
            );
            deleteItem(key);
        }
    }

    private Notification mapToNotification(Map<String, AttributeValue> item) {
        Notification notification = new Notification();
        notification.setId(getString(item, "id"));
        notification.setTenantId(getString(item, "tenantId"));
        notification.setRecipientId(getString(item, "recipientId"));
        notification.setRecipientEmail(getString(item, "recipientEmail"));
        String type = getString(item, "type");
        if (type != null) notification.setType(NotificationType.valueOf(type));
        String channel = getString(item, "channel");
        if (channel != null) notification.setChannel(Notification.Channel.valueOf(channel));
        String status = getString(item, "status");
        if (status != null) notification.setStatus(Notification.Status.valueOf(status));
        notification.setSubject(getString(item, "subject"));
        notification.setBody(getString(item, "body"));
        notification.setScheduledAt(getInstant(item, "scheduledAt"));
        notification.setSentAt(getInstant(item, "sentAt"));
        notification.setReadAt(getInstant(item, "readAt"));
        notification.setRetryCount(getInt(item, "retryCount", 0));
        notification.setMaxRetries(getInt(item, "maxRetries", 3));
        notification.setCreatedAt(getInstant(item, "createdAt"));
        return notification;
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.s() != null ? v.s() : null;
    }

    private int getInt(Map<String, AttributeValue> item, String key, int defaultValue) {
        AttributeValue v = item.get(key);
        if (v != null && v.n() != null) return Integer.parseInt(v.n());
        return defaultValue;
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
