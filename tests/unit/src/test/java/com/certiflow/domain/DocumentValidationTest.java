package com.certiflow.domain;

import com.certiflow.domain.exception.DocumentValidationException;
import com.certiflow.domain.model.*;
import com.certiflow.domain.service.DocumentValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class DocumentValidationTest {

    private DocumentValidator validator;

    @BeforeEach
    void setUp() {
        validator = new DocumentValidator();
    }

    @Test
    void shouldAcceptValidPdfContentType() {
        Document document = createDocument("application/pdf");
        assertDoesNotThrow(() -> validator.validateContentType(document));
    }

    @Test
    void shouldAcceptValidImageContentTypes() {
        Document jpeg = createDocument("image/jpeg");
        Document png = createDocument("image/png");
        Document tiff = createDocument("image/tiff");
        assertAll(
            () -> assertDoesNotThrow(() -> validator.validateContentType(jpeg)),
            () -> assertDoesNotThrow(() -> validator.validateContentType(png)),
            () -> assertDoesNotThrow(() -> validator.validateContentType(tiff))
        );
    }

    @ParameterizedTest
    @ValueSource(strings = {"text/html", "application/xml", "application/exe", "text/plain", "image/gif"})
    void shouldRejectInvalidContentTypes(String contentType) {
        Document document = createDocument(contentType);
        assertThrows(DocumentValidationException.class, () -> validator.validateContentType(document));
    }

    @Test
    void shouldThrowWhenContentTypeIsNull() {
        Document document = createDocument(null);
        assertThrows(DocumentValidationException.class, () -> validator.validateContentType(document));
    }

    @Test
    void shouldThrowWhenContentTypeIsEmpty() {
        Document document = createDocument("");
        assertThrows(DocumentValidationException.class, () -> validator.validateContentType(document));
    }

    @Test
    void shouldAcceptFileSizeWithinLimit() {
        Document document = createDocument("application/pdf");
        document.setFileSizeBytes(5_000_000L);
        assertDoesNotThrow(() -> validator.validateFileSize(document));
    }

    @Test
    void shouldAcceptFileSizeExactlyAtLimit() {
        Document document = createDocument("application/pdf");
        document.setFileSizeBytes(10_000_000L);
        assertDoesNotThrow(() -> validator.validateFileSize(document));
    }

    @Test
    void shouldRejectFileSizeExceedingLimit() {
        Document document = createDocument("application/pdf");
        document.setFileSizeBytes(10_000_001L);
        DocumentValidationException ex = assertThrows(DocumentValidationException.class,
            () -> validator.validateFileSize(document));
        assertTrue(ex.getMessage().contains("10MB"));
    }

    @Test
    void shouldRejectNegativeFileSize() {
        Document document = createDocument("application/pdf");
        document.setFileSizeBytes(-1L);
        assertThrows(DocumentValidationException.class, () -> validator.validateFileSize(document));
    }

    @Test
    void shouldRejectZeroFileSize() {
        Document document = createDocument("application/pdf");
        document.setFileSizeBytes(0L);
        assertThrows(DocumentValidationException.class, () -> validator.validateFileSize(document));
    }

    @Test
    void shouldSanitizeFilenameWithSpecialCharacters() {
        String unsafe = "../../etc/passwd<script>alert(1)</script>file.pdf";
        String sanitized = validator.sanitizeFilename(unsafe);
        assertFalse(sanitized.contains("../"));
        assertFalse(sanitized.contains("<script>"));
        assertFalse(sanitized.contains(">"));
        assertTrue(sanitized.endsWith(".pdf"));
    }

    @Test
    void shouldSanitizeFilenameWithSpaces() {
        String unsafe = "my document (final).pdf";
        String sanitized = validator.sanitizeFilename(unsafe);
        assertFalse(sanitized.contains(" "));
        assertTrue(sanitized.contains("-") || sanitized.contains("_"));
    }

    @Test
    void shouldPreserveSimpleFilename() {
        String safe = "relatorio_2024.pdf";
        assertEquals(safe, validator.sanitizeFilename(safe));
    }

    @Test
    void shouldRejectEmptyFilename() {
        assertThrows(DocumentValidationException.class, () -> validator.validateFilename(""));
    }

    @Test
    void shouldRejectNullFilename() {
        assertThrows(DocumentValidationException.class, () -> validator.validateFilename(null));
    }

    @Test
    void shouldRejectFilenameWithOnlyWhitespace() {
        assertThrows(DocumentValidationException.class, () -> validator.validateFilename("   "));
    }

    @Test
    void shouldRejectFilenameWithoutExtension() {
        assertThrows(DocumentValidationException.class, () -> validator.validateFilename("document"));
    }

    @Test
    void shouldAcceptValidFilename() {
        assertDoesNotThrow(() -> validator.validateFilename("relatorio_2024.pdf"));
    }

    @Test
    void shouldAcceptFilenameWithMultipleDots() {
        assertDoesNotThrow(() -> validator.validateFilename("relatorio.final.2024.pdf"));
    }

    @Test
    void shouldRejectFilenameWithOnlyExtension() {
        assertThrows(DocumentValidationException.class, () -> validator.validateFilename(".pdf"));
    }

    @Test
    void shouldPerformFullValidation() {
        Document validDoc = Document.builder()
            .id("doc-1")
            .contentType("application/pdf")
            .fileSizeBytes(5_000_000L)
            .originalFilename("relatorio.pdf")
            .build();
        assertDoesNotThrow(() -> validator.validate(validDoc));
    }

    @Test
    void shouldFailFullValidationWithInvalidContentType() {
        Document invalidDoc = Document.builder()
            .id("doc-1")
            .contentType("text/html")
            .fileSizeBytes(5_000_000L)
            .originalFilename("relatorio.html")
            .build();
        assertThrows(DocumentValidationException.class, () -> validator.validate(invalidDoc));
    }

    @Test
    void shouldFailFullValidationWithOversizedFile() {
        Document invalidDoc = Document.builder()
            .id("doc-1")
            .contentType("application/pdf")
            .fileSizeBytes(50_000_000L)
            .originalFilename("relatorio.pdf")
            .build();
        assertThrows(DocumentValidationException.class, () -> validator.validate(invalidDoc));
    }

    private Document createDocument(String contentType) {
        return Document.builder()
            .id("doc-1")
            .contentType(contentType)
            .fileSizeBytes(1_000_000L)
            .originalFilename("document.pdf")
            .build();
    }
}
