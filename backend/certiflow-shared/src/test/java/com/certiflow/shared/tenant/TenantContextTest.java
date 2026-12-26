package com.certiflow.shared.tenant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TenantContextTest {
    @AfterEach
    void reset() {
        TenantContext.clear();
    }

    @Test
    void restoresActorAfterNestedFailure() {
        TenantContext.runWithContext("a", "1", "a@example.com", () -> {
            assertThrows(IllegalStateException.class, () ->
                TenantContext.runWithContext("b", "2", "b@example.com", () -> {
                    assertEquals("b", TenantContext.getTenantId());
                    assertEquals("2", TenantContext.getUserId());
                    throw new IllegalStateException("cancel");
                }));
            assertEquals("a", TenantContext.getTenantId());
            assertEquals("1", TenantContext.getUserId());
            assertEquals("a@example.com", TenantContext.getUserEmail());
        });
        assertNull(TenantContext.getTenantId());
        assertNull(TenantContext.getUserId());
        assertNull(TenantContext.getUserEmail());
    }

    @Test
    void restoresAnEmptyThreadAfterFailure() {
        assertThrows(IllegalStateException.class, () ->
            TenantContext.runWithTenant("a", () -> {
                throw new IllegalStateException("cancel");
            }));
        assertNull(TenantContext.getTenantId());
    }
}
