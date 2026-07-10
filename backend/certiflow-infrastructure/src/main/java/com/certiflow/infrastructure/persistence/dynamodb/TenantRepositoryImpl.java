package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.Tenant;
import com.certiflow.domain.repository.TenantRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
public class TenantRepositoryImpl extends DynamoDbRepository implements TenantRepository {

    @Inject
    public TenantRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public Tenant save(Tenant tenant) {
        Map<String, AttributeValue> item = new HashMap<>();
        item.put(PK, AttributeValue.fromS(DynamoDbKeyProvider.tenantPk(tenant.getId())));
        item.put(SK, AttributeValue.fromS(DynamoDbKeyProvider.tenantSk()));
        item.put("entityType", AttributeValue.fromS("TENANT"));
        item.put("id", AttributeValue.fromS(tenant.getId()));
        item.put("name", AttributeValue.fromS(tenant.getName()));
        item.put("legalName", AttributeValue.fromS(tenant.getLegalName()));
        item.put("documentNumber", AttributeValue.fromS(tenant.getDocumentNumber()));
        item.put("email", AttributeValue.fromS(tenant.getEmail()));
        item.put("phone", AttributeValue.fromS(tenant.getPhone()));
        item.put("status", AttributeValue.fromS(tenant.getStatus().name()));
        item.put("settings", AttributeValue.fromM(serializeSettings(tenant.getSettings())));
        item.put("createdAt", AttributeValue.fromS(tenant.getCreatedAt() != null ? tenant.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(tenant.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(tenant.getUpdatedAt() != null ? tenant.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(tenant.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(tenant.getVersion())));

        item.put(GSI6_PK, AttributeValue.fromS(tenant.getEmail()));
        item.put(GSI6_SK, AttributeValue.fromS(tenant.getId()));

        putItem(item);
        return tenant;
    }

    @Override
    public Optional<Tenant> findById(String id) {
        Map<String, AttributeValue> key = buildKey(
            DynamoDbKeyProvider.tenantPk(id),
            DynamoDbKeyProvider.tenantSk()
        );
        return getItemOpt(key).map(this::mapToTenant);
    }

    @Override
    public Optional<Tenant> findByEmail(String email) {
        List<Map<String, AttributeValue>> items = query(
            GSI6_PK, email, GSI6_NAME
        );
        if (items.isEmpty()) return Optional.empty();
        String tenantId = items.get(0).get("id") != null ? items.get(0).get("id").s() : null;
        if (tenantId == null) return Optional.empty();
        return findById(tenantId);
    }

    @Override
    public Optional<Tenant> findByDocumentNumber(String documentNumber) {
        return scanWithFilter(
            "documentNumber = :doc",
            Map.of(),
            Map.of(":doc", AttributeValue.fromS(documentNumber))
        ).stream().findFirst().map(this::mapToTenant);
    }

    @Override
    public void deleteById(String id) {
        Map<String, AttributeValue> key = buildKey(
            DynamoDbKeyProvider.tenantPk(id),
            DynamoDbKeyProvider.tenantSk()
        );
        deleteItem(key);
    }

    private Tenant mapToTenant(Map<String, AttributeValue> item) {
        Tenant tenant = new Tenant();
        tenant.setId(getString(item, "id"));
        tenant.setName(getString(item, "name"));
        tenant.setLegalName(getString(item, "legalName"));
        tenant.setDocumentNumber(getString(item, "documentNumber"));
        tenant.setEmail(getString(item, "email"));
        tenant.setPhone(getString(item, "phone"));
        String status = getString(item, "status");
        if (status != null) tenant.setStatus(Tenant.Status.valueOf(status));
        tenant.setSettings(deserializeSettings(item.get("settings")));
        tenant.setCreatedAt(getInstant(item, "createdAt"));
        tenant.setCreatedBy(getString(item, "createdBy"));
        tenant.setUpdatedAt(getInstant(item, "updatedAt"));
        tenant.setUpdatedBy(getString(item, "updatedBy"));
        tenant.setVersion(getInt(item, "version", 0));
        return tenant;
    }

    private com.certiflow.domain.entity.TenantSettings deserializeSettings(AttributeValue av) {
        if (av == null || !av.hasM()) return com.certiflow.domain.entity.TenantSettings.createDefault();
        Map<String, AttributeValue> m = av.m();
        java.util.List<String> allowedDomains = new java.util.ArrayList<>();
        if (m.containsKey("allowedDomains") && m.get("allowedDomains").hasL()) {
            for (AttributeValue v : m.get("allowedDomains").l()) {
                if (v.s() != null) allowedDomains.add(v.s());
            }
        }
        boolean autoBlockEnabled = m.containsKey("autoBlockEnabled") && m.get("autoBlockEnabled").bool() != null
            ? m.get("autoBlockEnabled").bool() : false;
        int autoBlockGracePeriodDays = m.containsKey("autoBlockGracePeriodDays") && m.get("autoBlockGracePeriodDays").n() != null
            ? Integer.parseInt(m.get("autoBlockGracePeriodDays").n()) : 30;
        java.util.List<Integer> expirationAlertDays = new java.util.ArrayList<>();
        if (m.containsKey("expirationAlertDays") && m.get("expirationAlertDays").hasL()) {
            for (AttributeValue v : m.get("expirationAlertDays").l()) {
                if (v.n() != null) expirationAlertDays.add(Integer.parseInt(v.n()));
            }
        }
        String language = m.containsKey("language") && m.get("language").s() != null ? m.get("language").s() : "pt-BR";
        String timezone = m.containsKey("timezone") && m.get("timezone").s() != null ? m.get("timezone").s() : "America/Sao_Paulo";
        return new com.certiflow.domain.entity.TenantSettings(allowedDomains, autoBlockEnabled, autoBlockGracePeriodDays, expirationAlertDays, language, timezone);
    }

    private Map<String, AttributeValue> serializeSettings(com.certiflow.domain.entity.TenantSettings settings) {
        if (settings == null) return Map.of();
        Map<String, AttributeValue> m = new HashMap<>();
        if (settings.allowedDomains() != null) {
            m.put("allowedDomains", AttributeValue.fromL(settings.allowedDomains().stream().map(AttributeValue::fromS).toList()));
        }
        m.put("autoBlockEnabled", AttributeValue.fromBool(settings.autoBlockEnabled()));
        m.put("autoBlockGracePeriodDays", AttributeValue.fromN(String.valueOf(settings.autoBlockGracePeriodDays())));
        if (settings.expirationAlertDays() != null) {
            m.put("expirationAlertDays", AttributeValue.fromL(settings.expirationAlertDays().stream().map(d -> AttributeValue.fromN(String.valueOf(d))).toList()));
        }
        m.put("language", AttributeValue.fromS(settings.language()));
        m.put("timezone", AttributeValue.fromS(settings.timezone()));
        return m;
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
