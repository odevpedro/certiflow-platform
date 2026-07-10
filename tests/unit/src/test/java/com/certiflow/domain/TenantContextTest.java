package com.certiflow.domain;

import com.certiflow.domain.model.TenantId;
import com.certiflow.domain.service.TenantContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.*;

class TenantContextTest {

    @BeforeEach
    @AfterEach
    void clearContext() {
        TenantContext.clear();
    }

    @Test
    void shouldBeEmptyByDefault() {
        assertNull(TenantContext.getCurrentTenantId());
    }

    @Test
    void shouldSetAndGetTenantId() {
        TenantId tenantId = TenantId.of("tenant-1");
        TenantContext.set(tenantId);
        assertEquals(tenantId, TenantContext.getCurrentTenantId());
    }

    @Test
    void shouldClearTenantContext() {
        TenantContext.set(TenantId.of("tenant-1"));
        TenantContext.clear();
        assertNull(TenantContext.getCurrentTenantId());
    }

    @Test
    void shouldExecuteWithTenantAndRestoreAfter() {
        TenantId original = TenantId.of("original-tenant");
        TenantContext.set(original);

        TenantId innerTenant = TenantId.of("inner-tenant");
        TenantContext.executeWithTenant(innerTenant, () -> {
            assertEquals(innerTenant, TenantContext.getCurrentTenantId());
        });

        assertEquals(original, TenantContext.getCurrentTenantId());
    }

    @Test
    void shouldExecuteWithTenantWhenContextIsEmpty() {
        TenantId tenantId = TenantId.of("tenant-1");
        TenantContext.executeWithTenant(tenantId, () -> {
            assertEquals(tenantId, TenantContext.getCurrentTenantId());
        });
        assertNull(TenantContext.getCurrentTenantId());
    }

    @Test
    void shouldRestoreOriginalWhenExecuteWithTenantThrows() {
        TenantId original = TenantId.of("original-tenant");
        TenantContext.set(original);

        TenantId innerTenant = TenantId.of("inner-tenant");
        assertThrows(RuntimeException.class, () ->
            TenantContext.executeWithTenant(innerTenant, () -> {
                throw new RuntimeException("Test exception");
            })
        );

        assertEquals(original, TenantContext.getCurrentTenantId());
    }

    @Test
    @Timeout(5)
    void shouldIsolateContextBetweenThreads() throws Exception {
        TenantContext.set(TenantId.of("main-thread-tenant"));

        CyclicBarrier barrier = new CyclicBarrier(2);
        Phaser phaser = new Phaser(2);

        ExecutorService executor = Executors.newSingleThreadExecutor();
        Future<TenantId> future = executor.submit(() -> {
            barrier.await();
            TenantId threadTenant = TenantContext.getCurrentTenantId();
            TenantContext.set(TenantId.of("worker-thread-tenant"));
            phaser.arriveAndAwaitAdvance();
            return threadTenant;
        });

        barrier.await();
        assertNull(future.get(), "Worker thread should not inherit parent's tenant context");

        assertEquals(TenantId.of("main-thread-tenant"), TenantContext.getCurrentTenantId());

        phaser.arriveAndDeregister();
        executor.shutdown();
    }

    @Test
    @Timeout(5)
    void shouldMaintainIsolationWithMultipleThreads() throws Exception {
        int threadCount = 5;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch latch = new CountDownLatch(threadCount);

        for (int i = 0; i < threadCount; i++) {
            final int threadNum = i;
            executor.submit(() -> {
                TenantContext.set(TenantId.of("thread-" + threadNum));
                TenantContext.clear();
                latch.countDown();
            });
        }

        assertTrue(latch.await(3, TimeUnit.SECONDS));
        assertNull(TenantContext.getCurrentTenantId());
        executor.shutdown();
    }

    @Test
    void shouldSupportNestedExecution() {
        TenantId outer = TenantId.of("outer");
        TenantId inner = TenantId.of("inner");
        TenantId innermost = TenantId.of("innermost");

        TenantContext.executeWithTenant(outer, () -> {
            assertEquals(outer, TenantContext.getCurrentTenantId());

            TenantContext.executeWithTenant(inner, () -> {
                assertEquals(inner, TenantContext.getCurrentTenantId());

                TenantContext.executeWithTenant(innermost, () -> {
                    assertEquals(innermost, TenantContext.getCurrentTenantId());
                });

                assertEquals(inner, TenantContext.getCurrentTenantId());
            });

            assertEquals(outer, TenantContext.getCurrentTenantId());
        });

        assertNull(TenantContext.getCurrentTenantId());
    }

    @Test
    void shouldReturnNullFromCallableWhenNoTenantSet() {
        String result = TenantContext.executeWithTenant(null, () -> "executed");
        assertEquals("executed", result);
    }

    @Test
    void shouldReturnValueFromCallable() {
        TenantId tenant = TenantId.of("tenant-callable");
        Integer result = TenantContext.executeWithTenant(tenant, () -> 42);
        assertEquals(42, result);
    }

    @Test
    void shouldSetSameTenantMultipleTimes() {
        TenantId tenant = TenantId.of("same-tenant");
        TenantContext.set(tenant);
        TenantContext.set(tenant);
        assertEquals(tenant, TenantContext.getCurrentTenantId());
        TenantContext.clear();
        assertNull(TenantContext.getCurrentTenantId());
    }
}
