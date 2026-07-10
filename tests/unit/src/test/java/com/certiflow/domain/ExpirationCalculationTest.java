package com.certiflow.domain;

import com.certiflow.domain.model.Document;
import com.certiflow.domain.model.DocumentStatus;
import com.certiflow.domain.model.ExpirationAlert;
import com.certiflow.domain.service.ExpirationCalculator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class ExpirationCalculationTest {

    private ExpirationCalculator calculator;

    @BeforeEach
    void setUp() {
        calculator = new ExpirationCalculator();
    }

    @Test
    void shouldBeExpiringWhenWithin60Days() {
        LocalDate expirationDate = LocalDate.now().plusDays(45);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.EXPIRING, alert.suggestedStatus());
        assertTrue(alert.shouldNotify());
        assertFalse(alert.isExpired());
        assertEquals(45, alert.daysUntilExpiration());
    }

    @Test
    void shouldBeExpiringWithAlertWhenWithin30Days() {
        LocalDate expirationDate = LocalDate.now().plusDays(15);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.EXPIRING, alert.suggestedStatus());
        assertTrue(alert.shouldNotify());
        assertTrue(alert.isUrgent());
        assertEquals(15, alert.daysUntilExpiration());
    }

    @Test
    void shouldBeExpiredWhenPastDue() {
        LocalDate expirationDate = LocalDate.now().minusDays(5);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.EXPIRED, alert.suggestedStatus());
        assertTrue(alert.isExpired());
        assertTrue(alert.shouldNotify());
        assertEquals(-5, alert.daysUntilExpiration());
    }

    @Test
    void shouldBeExpiredWhenExactlyToday() {
        LocalDate expirationDate = LocalDate.now();
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.EXPIRED, alert.suggestedStatus());
        assertTrue(alert.isExpired());
    }

    @Test
    void shouldReturnNoAlertWhenNoExpiration() {
        Document doc = createDocument(null);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.APPROVED, alert.suggestedStatus());
        assertFalse(alert.shouldNotify());
        assertFalse(alert.isExpired());
        assertEquals(0, alert.daysUntilExpiration());
    }

    @Test
    void shouldNotTriggerWhenExpirationIsFarFuture() {
        LocalDate expirationDate = LocalDate.now().plusDays(365);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.APPROVED, alert.suggestedStatus());
        assertFalse(alert.shouldNotify());
    }

    @Test
    void shouldTriggerAtExactly60Days() {
        LocalDate expirationDate = LocalDate.now().plusDays(60);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.EXPIRING, alert.suggestedStatus());
        assertTrue(alert.shouldNotify());
    }

    @Test
    void shouldNotTriggerAt61Days() {
        LocalDate expirationDate = LocalDate.now().plusDays(61);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(DocumentStatus.APPROVED, alert.suggestedStatus());
        assertFalse(alert.shouldNotify());
    }

    @Test
    void shouldBeUrgentWhenWithin7Days() {
        LocalDate expirationDate = LocalDate.now().plusDays(3);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertTrue(alert.isUrgent());
        assertTrue(alert.shouldNotify());
    }

    @Test
    void shouldIncludeDocumentReferenceInAlert() {
        LocalDate expirationDate = LocalDate.now().plusDays(30);
        Document doc = createDocument(expirationDate);

        ExpirationAlert alert = calculator.calculate(doc);

        assertEquals(doc.id(), alert.documentId());
        assertEquals(doc.type(), alert.documentType());
        assertEquals(doc.supplierId(), alert.supplierId());
    }

    @Test
    void shouldThrowWhenDocumentIsNull() {
        assertThrows(IllegalArgumentException.class, () -> calculator.calculate(null));
    }

    @Test
    void shouldHandleDocumentAlreadyExpiredAndReuploaded() {
        LocalDate expirationDate = LocalDate.now().plusDays(90);
        Document doc = Document.builder()
            .id("doc-renovado")
            .type("CERTIFICATE")
            .supplierId("supplier-1")
            .status(DocumentStatus.APPROVED)
            .expirationDate(expirationDate)
            .build();

        ExpirationAlert alert = calculator.calculate(doc);
        assertFalse(alert.shouldNotify());
        assertEquals(DocumentStatus.APPROVED, alert.suggestedStatus());
    }

    private Document createDocument(LocalDate expirationDate) {
        return Document.builder()
            .id("doc-1")
            .type("CERTIFICATE")
            .supplierId("supplier-1")
            .status(DocumentStatus.APPROVED)
            .expirationDate(expirationDate)
            .build();
    }
}
