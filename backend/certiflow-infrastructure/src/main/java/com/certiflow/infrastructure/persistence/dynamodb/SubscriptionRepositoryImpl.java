package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.Subscription;
import com.certiflow.domain.repository.SubscriptionRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class SubscriptionRepositoryImpl extends DynamoDbRepository implements SubscriptionRepository {

    @Inject
    public SubscriptionRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public Subscription save(Subscription subscription) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(subscription.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.subscriptionSk()));
        item.put("entityType", AttributeValue.fromS("SUBSCRIPTION"));
        item.put("id", AttributeValue.fromS(subscription.getId()));
        item.put("tenantId", AttributeValue.fromS(subscription.getTenantId()));
        item.put("planCode", AttributeValue.fromS(subscription.getPlanCode().name()));
        item.put("status", AttributeValue.fromS(subscription.getStatus().name()));
        item.put("startDate", AttributeValue.fromS(subscription.getStartDate() != null ? subscription.getStartDate().toString() : ""));
        item.put("endDate", AttributeValue.fromS(subscription.getEndDate() != null ? subscription.getEndDate().toString() : ""));
        item.put("trialEndDate", AttributeValue.fromS(subscription.getTrialEndDate() != null ? subscription.getTrialEndDate().toString() : ""));
        item.put("autoRenew", AttributeValue.fromBool(subscription.isAutoRenew()));
        item.put("maxSuppliers", AttributeValue.fromN(String.valueOf(subscription.getMaxSuppliers())));
        item.put("maxDocuments", AttributeValue.fromN(String.valueOf(subscription.getMaxDocuments())));
        item.put("maxUsers", AttributeValue.fromN(String.valueOf(subscription.getMaxUsers())));
        item.put("storageLimitBytes", AttributeValue.fromN(String.valueOf(subscription.getStorageLimitBytes())));
        item.put("stripeCustomerId", AttributeValue.fromS(subscription.getStripeCustomerId() != null ? subscription.getStripeCustomerId() : ""));
        item.put("stripeSubscriptionId", AttributeValue.fromS(subscription.getStripeSubscriptionId() != null ? subscription.getStripeSubscriptionId() : ""));
        item.put("createdAt", AttributeValue.fromS(subscription.getCreatedAt() != null ? subscription.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(subscription.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(subscription.getUpdatedAt() != null ? subscription.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(subscription.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(subscription.getVersion())));
        putItem(item);
        return subscription;
    }

    @Override
    public Optional<Subscription> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("SUBSCRIPTION")))
            .stream().findFirst().map(this::mapToSubscription);
    }

    @Override
    public Optional<Subscription> findByTenantId(String tenantId) {
        Map<String, AttributeValue> key = buildKey(
            DynamoDbKeyProvider.tenantPk(tenantId),
            DynamoDbKeyProvider.subscriptionSk()
        );
        return getItemOpt(key).map(this::mapToSubscription);
    }

    @Override
    public void deleteById(String id) {
        Subscription sub = findById(id).orElse(null);
        if (sub != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(sub.getTenantId()),
                DynamoDbKeyProvider.subscriptionSk()
            );
            deleteItem(key);
        }
    }

    private Subscription mapToSubscription(Map<String, AttributeValue> item) {
        Subscription sub = new Subscription();
        sub.setId(getString(item, "id"));
        sub.setTenantId(getString(item, "tenantId"));
        String plan = getString(item, "planCode");
        if (plan != null) sub.setPlanCode(Subscription.PlanCode.valueOf(plan));
        String status = getString(item, "status");
        if (status != null) sub.setStatus(Subscription.Status.valueOf(status));
        sub.setStartDate(getInstant(item, "startDate"));
        sub.setEndDate(getInstant(item, "endDate"));
        sub.setTrialEndDate(getInstant(item, "trialEndDate"));
        sub.setAutoRenew(getBoolean(item, "autoRenew"));
        sub.setMaxSuppliers(getInt(item, "maxSuppliers", 0));
        sub.setMaxDocuments(getInt(item, "maxDocuments", 0));
        sub.setMaxUsers(getInt(item, "maxUsers", 0));
        sub.setStorageLimitBytes(getLong(item, "storageLimitBytes", 0));
        sub.setStripeCustomerId(getString(item, "stripeCustomerId", null));
        sub.setStripeSubscriptionId(getString(item, "stripeSubscriptionId", null));
        sub.setCreatedAt(getInstant(item, "createdAt"));
        sub.setCreatedBy(getString(item, "createdBy"));
        sub.setUpdatedAt(getInstant(item, "updatedAt"));
        sub.setUpdatedBy(getString(item, "updatedBy"));
        sub.setVersion(getInt(item, "version", 0));
        return sub;
    }

    private String getString(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.s() != null ? v.s() : null;
    }

    private String getString(Map<String, AttributeValue> item, String key, String defaultValue) {
        String v = getString(item, key);
        return v != null && !v.isBlank() ? v : defaultValue;
    }

    private int getInt(Map<String, AttributeValue> item, String key, int defaultValue) {
        AttributeValue v = item.get(key);
        if (v != null && v.n() != null) return Integer.parseInt(v.n());
        return defaultValue;
    }

    private long getLong(Map<String, AttributeValue> item, String key, long defaultValue) {
        AttributeValue v = item.get(key);
        if (v != null && v.n() != null) return Long.parseLong(v.n());
        return defaultValue;
    }

    private boolean getBoolean(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.bool() != null && v.bool();
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
