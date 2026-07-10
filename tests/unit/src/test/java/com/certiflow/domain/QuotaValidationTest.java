package com.certiflow.domain;

import com.certiflow.domain.exception.QuotaExceededException;
import com.certiflow.domain.model.Quota;
import com.certiflow.domain.model.QuotaMetric;
import com.certiflow.domain.model.TenantId;
import com.certiflow.domain.service.QuotaValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class QuotaValidationTest {

    private QuotaValidator validator;

    @BeforeEach
    void setUp() {
        validator = new QuotaValidator();
    }

    @Test
    void shouldAllowWhenUnderLimit() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(100)
            .currentUsage(50)
            .build();

        assertDoesNotThrow(() -> validator.validate(quota, 1));
    }

    @Test
    void shouldAllowWhenAtLimitButIncrementIsZero() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(100)
            .currentUsage(100)
            .build();

        assertDoesNotThrow(() -> validator.validate(quota, 0));
    }

    @Test
    void shouldThrowWhenAtLimitAndIncrementing() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(100)
            .currentUsage(100)
            .build();

        QuotaExceededException ex = assertThrows(QuotaExceededException.class,
            () -> validator.validate(quota, 1));
        assertTrue(ex.getMessage().contains("100"));
        assertTrue(ex.getMessage().contains("SUPPLIER_COUNT"));
    }

    @Test
    void shouldThrowWhenOverLimit() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(100)
            .currentUsage(101)
            .build();

        assertThrows(QuotaExceededException.class, () -> validator.validate(quota, 0));
    }

    @Test
    void shouldAllowAfterIncrementWhenUnderLimit() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(100)
            .currentUsage(95)
            .build();

        assertDoesNotThrow(() -> validator.validate(quota, 5));
        assertEquals(100, quota.currentUsage() + 5);
    }

    @Test
    void shouldThrowWhenIncrementExceedsLimit() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(100)
            .currentUsage(99)
            .build();

        assertThrows(QuotaExceededException.class, () -> validator.validate(quota, 5));
    }

    @ParameterizedTest
    @MethodSource("quotaMetrics")
    void shouldValidateDifferentMetricTypes(QuotaMetric metric) {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(metric)
            .limit(50)
            .currentUsage(25)
            .build();

        assertDoesNotThrow(() -> validator.validate(quota, 1));
    }

    @Test
    void shouldThrowWhenTenantIdIsNull() {
        Quota quota = Quota.builder()
            .tenantId(null)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(100)
            .currentUsage(50)
            .build();
        assertThrows(IllegalArgumentException.class, () -> validator.validate(quota, 1));
    }

    @Test
    void shouldThrowWhenQuotaIsNull() {
        assertThrows(IllegalArgumentException.class, () -> validator.validate(null, 1));
    }

    @Test
    void shouldAllowUnlimitedQuota() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.STORAGE_GB)
            .limit(-1)
            .currentUsage(999999)
            .build();

        assertDoesNotThrow(() -> validator.validate(quota, 100));
    }

    @Test
    void shouldThrowWhenLimitIsZeroAndUsageIsZero() {
        TenantId tenant = TenantId.of("tenant-1");
        Quota quota = Quota.builder()
            .tenantId(tenant)
            .metric(QuotaMetric.SUPPLIER_COUNT)
            .limit(0)
            .currentUsage(0)
            .build();

        assertThrows(QuotaExceededException.class, () -> validator.validate(quota, 1));
    }

    static Stream<Arguments> quotaMetrics() {
        return Stream.of(
            Arguments.of(QuotaMetric.SUPPLIER_COUNT),
            Arguments.of(QuotaMetric.DOCUMENT_COUNT),
            Arguments.of(QuotaMetric.USER_COUNT),
            Arguments.of(QuotaMetric.STORAGE_GB),
            Arguments.of(QuotaMetric.API_CALLS_PER_DAY)
        );
    }
}
