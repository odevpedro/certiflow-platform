package com.certiflow.domain;

import com.certiflow.domain.exception.ComplianceCalculationException;
import com.certiflow.domain.model.*;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class ComplianceCalculationTest {

    private final ComplianceEngine engine = new ComplianceEngine();

    @Test
    void shouldBeCompliantWhenAllDocumentsApproved() {
        ComplianceRule rule = createRule("RG", "ID_DOC");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("RG", DocumentStatus.APPROVED),
            createDocument("ID_DOC", DocumentStatus.APPROVED)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(ComplianceStatus.COMPLIANT, result.status());
        assertTrue(result.isCompliant());
        assertTrue(result.compliantRequirements().containsAll(Set.of("RG", "ID_DOC")));
    }

    @Test
    void shouldBeNonCompliantWhenDocumentsMissing() {
        ComplianceRule rule = createRule("RG", "ID_DOC", "CNPJ");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("RG", DocumentStatus.APPROVED)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(ComplianceStatus.NON_COMPLIANT, result.status());
        assertFalse(result.isCompliant());
        assertTrue(result.missingRequirements().containsAll(Set.of("ID_DOC", "CNPJ")));
    }

    @Test
    void shouldBeWarningWhenDocumentsExpired() {
        ComplianceRule rule = createRule("RG", "CERTIFICATE");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("RG", DocumentStatus.APPROVED),
            createDocument("CERTIFICATE", DocumentStatus.EXPIRED)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(ComplianceStatus.WARNING, result.status());
        assertTrue(result.expiredRequirements().contains("CERTIFICATE"));
    }

    @Test
    void shouldBeWarningWhenDocumentsExpiringSoon() {
        ComplianceRule rule = createRule("RG", "LICENSE");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("RG", DocumentStatus.APPROVED),
            createDocument("LICENSE", DocumentStatus.EXPIRING)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(ComplianceStatus.WARNING, result.status());
    }

    @Test
    void shouldBeNotEvaluatedWhenNoRequirements() {
        ComplianceRule rule = createRule();
        var supplier = createSupplier(SETUP_ID);
        ComplianceResult result = engine.calculate(supplier, rule, Collections.emptyList());
        assertEquals(ComplianceStatus.NOT_EVALUATED, result.status());
        assertFalse(result.isCompliant());
    }

    @Test
    void shouldCalculateMixedStatusesCorrectly() {
        ComplianceRule rule = createRule("A", "B", "C", "D", "E");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("A", DocumentStatus.APPROVED),
            createDocument("B", DocumentStatus.APPROVED),
            createDocument("C", DocumentStatus.EXPIRED),
            createDocument("E", DocumentStatus.PENDING)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(ComplianceStatus.NON_COMPLIANT, result.status());
        assertEquals(2, result.compliantRequirements().size());
        assertEquals(1, result.expiredRequirements().size());
        assertEquals(1, result.missingRequirements().size());
        assertEquals(1, result.pendingRequirements().size());
    }

    @Test
    void shouldThrowWhenSupplierIsNull() {
        assertThrows(ComplianceCalculationException.class,
            () -> engine.calculate(null, createRule("A"), List.of()));
    }

    @Test
    void shouldThrowWhenRuleIsNull() {
        assertThrows(ComplianceCalculationException.class,
            () -> engine.calculate(createSupplier(SETUP_ID), null, List.of()));
    }

    @Test
    void shouldTreatDocumentAsMissingWhenNotUploaded() {
        ComplianceRule rule = createRule("REQUIRED_DOC");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("REQUIRED_DOC", DocumentStatus.PENDING)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertTrue(result.missingRequirements().contains("REQUIRED_DOC"));
    }

    @Test
    void shouldCalculatePercentageCorrectly() {
        ComplianceRule rule = createRule("A", "B", "C", "D");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("A", DocumentStatus.APPROVED),
            createDocument("B", DocumentStatus.APPROVED),
            createDocument("C", DocumentStatus.REJECTED),
            createDocument("D", DocumentStatus.PENDING)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(50.0, result.compliancePercentage(), 0.01);
    }

    @Test
    void shouldBeOneHundredPercentWhenAllApproved() {
        ComplianceRule rule = createRule("A", "B");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("A", DocumentStatus.APPROVED),
            createDocument("B", DocumentStatus.APPROVED)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(100.0, result.compliancePercentage(), 0.01);
    }

    @Test
    void shouldBeZeroPercentWhenNoneApproved() {
        ComplianceRule rule = createRule("A", "B");
        var supplier = createSupplier(SETUP_ID);
        List<Document> docs = List.of(
            createDocument("A", DocumentStatus.PENDING),
            createDocument("B", DocumentStatus.REJECTED)
        );
        ComplianceResult result = engine.calculate(supplier, rule, docs);
        assertEquals(0.0, result.compliancePercentage(), 0.01);
    }

    private static final String SETUP_ID = "setup-supplier-1";

    private ComplianceRule createRule(String... requirementTypes) {
        return ComplianceRule.builder()
            .id(UUID.randomUUID().toString())
            .name("Test Rule")
            .requirementTypes(Set.of(requirementTypes))
            .build();
    }

    private Supplier createSupplier(String id) {
        return Supplier.builder()
            .id(id)
            .name("Test Supplier")
            .status(SupplierStatus.ACTIVE)
            .tenantId("tenant-1")
            .build();
    }

    private Document createDocument(String type, DocumentStatus status) {
        return Document.builder()
            .id(UUID.randomUUID().toString())
            .type(type)
            .status(status)
            .supplierId(SETUP_ID)
            .tenantId("tenant-1")
            .uploadedAt(status == DocumentStatus.PENDING ? null : LocalDate.now())
            .build();
    }
}
