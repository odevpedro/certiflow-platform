package com.certiflow.infrastructure.persistence.dynamodb;

import com.certiflow.domain.entity.Supplier;
import com.certiflow.domain.entity.SupplierContact;
import com.certiflow.domain.enumeration.ComplianceStatus;
import com.certiflow.domain.enumeration.SupplierStatus;
import com.certiflow.domain.repository.SupplierRepository;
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
public class SupplierRepositoryImpl extends DynamoDbRepository implements SupplierRepository {

    @Inject
    public SupplierRepositoryImpl(DynamoDbClient dynamoDbClient) {
        super(dynamoDbClient);
    }

    @Override
    public Supplier save(Supplier supplier) {
        Map<String, AttributeValue> item = new HashMap<>();
        String tenantPk = DynamoDbKeyProvider.tenantPk(supplier.getTenantId());
        String supplierSk = DynamoDbKeyProvider.supplierSk() + "#" + supplier.getId();

        item.put(PK, AttributeValue.fromS(tenantPk));
        item.put(SK, AttributeValue.fromS(supplierSk));
        item.put("entityType", AttributeValue.fromS("SUPPLIER"));
        item.put("id", AttributeValue.fromS(supplier.getId()));
        item.put("tenantId", AttributeValue.fromS(supplier.getTenantId()));
        item.put("legalName", AttributeValue.fromS(supplier.getLegalName()));
        item.put("tradingName", AttributeValue.fromS(supplier.getTradingName()));
        item.put("documentNumber", AttributeValue.fromS(supplier.getDocumentNumber()));
        item.put("email", AttributeValue.fromS(supplier.getEmail()));
        item.put("phone", AttributeValue.fromS(supplier.getPhone() != null ? supplier.getPhone() : ""));
        item.put("website", AttributeValue.fromS(supplier.getWebsite() != null ? supplier.getWebsite() : ""));
        item.put("status", AttributeValue.fromS(supplier.getStatus().name()));
        item.put("categoryId", AttributeValue.fromS(supplier.getCategoryId() != null ? supplier.getCategoryId() : ""));
        item.put("complianceStatus", AttributeValue.fromS(supplier.getComplianceStatus() != null ? supplier.getComplianceStatus().name() : ComplianceStatus.NOT_EVALUATED.name()));
        item.put("blockedAt", AttributeValue.fromS(supplier.getBlockedAt() != null ? supplier.getBlockedAt().toString() : ""));
        item.put("blockedReason", AttributeValue.fromS(supplier.getBlockedReason() != null ? supplier.getBlockedReason() : ""));
        item.put("street", AttributeValue.fromS(supplier.getStreet() != null ? supplier.getStreet() : ""));
        item.put("number", AttributeValue.fromS(supplier.getNumber() != null ? supplier.getNumber() : ""));
        item.put("complement", AttributeValue.fromS(supplier.getComplement() != null ? supplier.getComplement() : ""));
        item.put("neighborhood", AttributeValue.fromS(supplier.getNeighborhood() != null ? supplier.getNeighborhood() : ""));
        item.put("city", AttributeValue.fromS(supplier.getCity() != null ? supplier.getCity() : ""));
        item.put("state", AttributeValue.fromS(supplier.getState() != null ? supplier.getState() : ""));
        item.put("zipCode", AttributeValue.fromS(supplier.getZipCode() != null ? supplier.getZipCode() : ""));
        item.put("country", AttributeValue.fromS(supplier.getCountry() != null ? supplier.getCountry() : ""));

        if (supplier.getContacts() != null && !supplier.getContacts().isEmpty()) {
            item.put("contacts", AttributeValue.fromL(supplier.getContacts().stream()
                .map(this::contactToMap)
                .map(AttributeValue::fromM)
                .collect(Collectors.toList())));
        }

        item.put("createdAt", AttributeValue.fromS(supplier.getCreatedAt() != null ? supplier.getCreatedAt().toString() : ""));
        item.put("createdBy", AttributeValue.fromS(supplier.getCreatedBy()));
        item.put("updatedAt", AttributeValue.fromS(supplier.getUpdatedAt() != null ? supplier.getUpdatedAt().toString() : ""));
        item.put("updatedBy", AttributeValue.fromS(supplier.getUpdatedBy()));
        item.put("version", AttributeValue.fromN(String.valueOf(supplier.getVersion())));

        item.put(GSI1_PK, AttributeValue.fromS(supplier.getTenantId()));
        item.put(GSI1_SK, AttributeValue.fromS(supplier.getStatus().name()));
        item.put(GSI4_PK, AttributeValue.fromS(supplier.getTenantId()));
        item.put(GSI4_SK, AttributeValue.fromS(supplier.getStatus().name()));
        item.put(GSI6_PK, AttributeValue.fromS(supplier.getEmail()));
        item.put(GSI6_SK, AttributeValue.fromS(supplier.getTenantId()));

        putItem(item);
        return supplier;
    }

    @Override
    public Optional<Supplier> findById(String id) {
        return scanWithFilter("id = :id AND entityType = :et",
            Map.of(),
            Map.of(":id", AttributeValue.fromS(id), ":et", AttributeValue.fromS("SUPPLIER")))
            .stream().findFirst().map(this::mapToSupplier);
    }

    @Override
    public Optional<Supplier> findByDocumentNumber(String documentNumber) {
        return scanWithFilter("documentNumber = :doc AND entityType = :et",
            Map.of(),
            Map.of(":doc", AttributeValue.fromS(documentNumber), ":et", AttributeValue.fromS("SUPPLIER")))
            .stream().findFirst().map(this::mapToSupplier);
    }

    @Override
    public Optional<Supplier> findByEmail(String email) {
        List<Map<String, AttributeValue>> items = query(GSI6_PK, email, GSI6_NAME);
        return items.stream()
            .filter(item -> {
                String et = item.get("entityType") != null ? item.get("entityType").s() : "";
                return "SUPPLIER".equals(et);
            })
            .findFirst()
            .map(this::mapToSupplier);
    }

    @Override
    public List<Supplier> findByTenantId(String tenantId) {
        return query(GSI1_PK, tenantId, GSI1_NAME).stream()
            .map(this::mapToSupplier)
            .collect(Collectors.toList());
    }

    @Override
    public List<Supplier> findByTenantIdAndStatus(String tenantId, SupplierStatus status) {
        Map<String, String> ean = new HashMap<>();
        ean.put("#pk", GSI1_PK);
        ean.put("#sk", GSI1_SK);
        Map<String, AttributeValue> eav = new HashMap<>();
        eav.put(":pk", AttributeValue.fromS(tenantId));
        eav.put(":sk", AttributeValue.fromS(status.name()));

        var response = dynamoDbClient.query(
            software.amazon.awssdk.services.dynamodb.model.QueryRequest.builder()
                .tableName(TABLE_NAME)
                .indexName(GSI1_NAME)
                .keyConditionExpression("#pk = :pk AND #sk = :sk")
                .expressionAttributeNames(ean)
                .expressionAttributeValues(eav)
                .build()
        );
        return response.items().stream().map(this::mapToSupplier).collect(Collectors.toList());
    }

    @Override
    public List<Supplier> findByCategoryId(String categoryId) {
        return scanWithFilter("categoryId = :catId AND entityType = :et",
            Map.of(),
            Map.of(":catId", AttributeValue.fromS(categoryId), ":et", AttributeValue.fromS("SUPPLIER")))
            .stream().map(this::mapToSupplier).collect(Collectors.toList());
    }

    @Override
    public long countByTenantId(String tenantId) {
        return findByTenantId(tenantId).size();
    }

    @Override
    public void deleteById(String id) {
        Supplier supplier = findById(id).orElse(null);
        if (supplier != null) {
            Map<String, AttributeValue> key = buildKey(
                DynamoDbKeyProvider.tenantPk(supplier.getTenantId()),
                DynamoDbKeyProvider.supplierSk() + "#" + id
            );
            deleteItem(key);
        }
    }

    private Supplier mapToSupplier(Map<String, AttributeValue> item) {
        Supplier supplier = new Supplier();
        supplier.setId(getString(item, "id"));
        supplier.setTenantId(getString(item, "tenantId"));
        supplier.setLegalName(getString(item, "legalName"));
        supplier.setTradingName(getString(item, "tradingName"));
        supplier.setDocumentNumber(getString(item, "documentNumber"));
        supplier.setEmail(getString(item, "email"));
        supplier.setPhone(getString(item, "phone", null));
        supplier.setWebsite(getString(item, "website", null));
        String status = getString(item, "status");
        if (status != null) supplier.setStatus(SupplierStatus.valueOf(status));
        supplier.setCategoryId(getString(item, "categoryId", null));
        String compStatus = getString(item, "complianceStatus");
        if (compStatus != null) supplier.setComplianceStatus(ComplianceStatus.valueOf(compStatus));
        supplier.setBlockedAt(getInstant(item, "blockedAt"));
        supplier.setBlockedReason(getString(item, "blockedReason", null));
        supplier.setStreet(getString(item, "street", null));
        supplier.setNumber(getString(item, "number", null));
        supplier.setComplement(getString(item, "complement", null));
        supplier.setNeighborhood(getString(item, "neighborhood", null));
        supplier.setCity(getString(item, "city", null));
        supplier.setState(getString(item, "state", null));
        supplier.setZipCode(getString(item, "zipCode", null));
        supplier.setCountry(getString(item, "country", null));
        List<SupplierContact> contacts = new ArrayList<>();
        AttributeValue contactsAV = item.get("contacts");
        if (contactsAV != null && contactsAV.hasL()) {
            for (AttributeValue c : contactsAV.l()) {
                if (c.hasM()) contacts.add(mapToContact(c.m()));
            }
        }
        supplier.setContacts(contacts);
        supplier.setCreatedAt(getInstant(item, "createdAt"));
        supplier.setCreatedBy(getString(item, "createdBy"));
        supplier.setUpdatedAt(getInstant(item, "updatedAt"));
        supplier.setUpdatedBy(getString(item, "updatedBy"));
        supplier.setVersion(getInt(item, "version", 0));
        return supplier;
    }

    private SupplierContact mapToContact(Map<String, AttributeValue> m) {
        return new SupplierContact(
            getString(m, "id"),
            getString(m, "name"),
            getString(m, "email"),
            getString(m, "phone"),
            getString(m, "position"),
            getBoolean(m, "isPrimary")
        );
    }

    private Map<String, AttributeValue> contactToMap(SupplierContact contact) {
        Map<String, AttributeValue> m = new HashMap<>();
        m.put("id", AttributeValue.fromS(contact.getId()));
        m.put("name", AttributeValue.fromS(contact.getName()));
        m.put("email", AttributeValue.fromS(contact.getEmail()));
        m.put("phone", AttributeValue.fromS(contact.getPhone()));
        m.put("position", AttributeValue.fromS(contact.getPosition()));
        m.put("isPrimary", AttributeValue.fromBool(contact.isPrimary()));
        return m;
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

    private boolean getBoolean(Map<String, AttributeValue> item, String key) {
        AttributeValue v = item.get(key);
        return v != null && v.bool() != null && v.bool();
    }

    private java.time.Instant getInstant(Map<String, AttributeValue> item, String key) {
        String s = getString(item, key);
        return s != null && !s.isBlank() ? java.time.Instant.parse(s) : null;
    }
}
