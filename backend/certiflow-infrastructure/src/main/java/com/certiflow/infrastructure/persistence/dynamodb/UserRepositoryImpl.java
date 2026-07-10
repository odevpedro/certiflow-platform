package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.User;
import com.certiflow.domain.enumeration.RoleType;
import com.certiflow.domain.enumeration.UserStatus;
import com.certiflow.domain.repository.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
public class UserRepositoryImpl extends DynamoDbRepository implements UserRepository {

    @Inject
    public UserRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public User save(User user) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(user.getTenantId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.userSk(user.getId())));
        item.put("entityType", AttributeValue.fromS("USER"));
        item.put("id", AttributeValue.fromS(user.getId()));
        item.put("tenantId", AttributeValue.fromS(user.getTenantId()));
        item.put("email", AttributeValue.fromS(user.getEmail()));
        item.put("passwordHash", AttributeValue.fromS(user.getPasswordHash()));
        item.put("displayName", AttributeValue.fromS(user.getDisplayName()));
        item.put("status", AttributeValue.fromS(user.getStatus().name()));
        item.put("supplierId", AttributeValue.fromS(user.getSupplierId() != null ? user.getSupplierId() : ""));
        if (user.getRoles() != null) {
            item.put("roles", AttributeValue.fromL(user.getRoles().stream()
                .map(r -> AttributeValue.fromS(r.name())).collect(Collectors.toList())));
        }
        item.put("lastLoginAt", AttributeValue.fromS(user.getLastLoginAt() != null ? user.getLastLoginAt().toString() : ""));
        item.put("createdAt", AttributeValue.fromS(user.getCreatedAt() != null ? user.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(user.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(user.getUpdatedAt() != null ? user.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(user.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(user.getVersion())));

        item.put(GSI1_PK, AttributeValue.fromS(user.getTenantId()));
        item.put(GSI1_SK, AttributeValue.fromS(user.getStatus().name()));
        item.put(GSI3_PK, AttributeValue.fromS(user.getTenantId()));
        item.put(GSI3_SK, AttributeValue.fromS(user.getId()));
        item.put(GSI6_PK, AttributeValue.fromS(user.getEmail()));
        item.put(GSI6_SK, AttributeValue.fromS(user.getTenantId()));

        putItem(item);
        return user;
    }

    @Override
    public Optional<User> findById(String id) {
        return scanWithFilter("id = :id", Map.of(), Map.of(":id", AttributeValue.fromS(id)))
            .stream().findFirst().map(this::mapToUser);
    }

    @Override
    public Optional<User> findByEmail(String email) {
        List<Map<String, AttributeValue>> items = query(GSI6_PK, email, GSI6_NAME);
        return items.stream().findFirst().map(this::mapToUser);
    }

    @Override
    public Optional<User> findByEmailAndTenantId(String email, String tenantId) {
        List<Map<String, AttributeValue>> items = query(GSI6_PK, email, GSI6_NAME);
        return items.stream()
            .filter(item -> {
                AttributeValue tv = item.get("tenantId");
                return tv != null && tenantId.equals(tv.s());
            })
            .findFirst()
            .map(this::mapToUser);
    }

    @Override
    public List<User> findByTenantId(String tenantId) {
        return query(DynamoDbKeyProvider.tenantPk(tenantId)).stream()
            .filter(item -> {
                String sk = item.get(SK) != null ? item.get(SK).s() : "";
                return sk.startsWith("USER#");
            })
            .map(this::mapToUser)
            .collect(Collectors.toList());
    }

    @Override
    public List<User> findBySupplierId(String supplierId) {
        return scanWithFilter("supplierId = :sid", Map.of(), Map.of(":sid", AttributeValue.fromS(supplierId)))
            .stream().map(this::mapToUser).collect(Collectors.toList());
    }

    @Override
    public void deleteById(String id) {
        User user = findById(id).orElse(null);
        if (user != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(user.getTenantId()),
                DynamoDbKeyProvider.userSk(id)
            );
            deleteItem(key);
        }
    }

    private User mapToUser(Map<String, AttributeValue> item) {
        User user = new User();
        user.setId(getString(item, "id"));
        user.setTenantId(getString(item, "tenantId"));
        user.setEmail(getString(item, "email"));
        user.setPasswordHash(getString(item, "passwordHash"));
        user.setDisplayName(getString(item, "displayName"));
        String status = getString(item, "status");
        if (status != null) user.setStatus(UserStatus.valueOf(status));
        user.setSupplierId(getString(item, "supplierId", null));
        List<RoleType> roles = new ArrayList<>();
        AttributeValue rolesAV = item.get("roles");
        if (rolesAV != null && rolesAV.hasL()) {
            for (AttributeValue r : rolesAV.l()) {
                if (r.s() != null) roles.add(RoleType.valueOf(r.s()));
            }
        }
        user.setRoles(roles);
        user.setLastLoginAt(getInstant(item, "lastLoginAt"));
        user.setCreatedAt(getInstant(item, "createdAt"));
        user.setCreatedBy(getString(item, "createdBy"));
        user.setUpdatedAt(getInstant(item, "updatedAt"));
        user.setUpdatedBy(getString(item, "updatedBy"));
        user.setVersion(getInt(item, "version", 0));
        return user;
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

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
