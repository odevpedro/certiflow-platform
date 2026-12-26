package com.certiflow.shared.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Checks filename normalization for upload keys. */
class SanitizationUtilTest {
    /** Keep a conventional file extension when shortening the base name. */
    @Test
    void preservesShortExtension() {
        String name = "a".repeat(300) + ".pdf";
        assertEquals("a".repeat(251) + ".pdf",
                SanitizationUtil.sanitizeFilename(name));
    }

    /** A very long suffix must never cause a negative substring index. */
    @Test
    void boundsLongExtension() {
        String name = "a." + "x".repeat(300);
        String result = SanitizationUtil.sanitizeFilename(name);
        assertEquals(255, result.length());
        assertTrue(SanitizationUtil.isValidFilename(result));
    }

    /** Normalize the path separators used on Linux and Windows. */
    @Test
    void handlesPathSegments() {
        String name = "../folder\\report.pdf";
        assertFalse(SanitizationUtil.isValidFilename(name));
        String result = SanitizationUtil.sanitizeFilename(name);
        assertTrue(SanitizationUtil.isValidFilename(result));
        assertEquals("unnamed", SanitizationUtil.sanitizeFilename(null));
    }
}
