package com.certiflow.domain;

import com.certiflow.domain.exception.IdempotencyConflictException;
import com.certiflow.domain.model.IdempotencyKey;
import com.certiflow.domain.model.IdempotencyRecord;
import com.certiflow.domain.service.IdempotencyService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;

class IdempotencyTest {

    private InMemoryIdempotencyStore store;
    private IdempotencyService service;

    @BeforeEach
    void setUp() {
        store = new InMemoryIdempotencyStore();
        service = new IdempotencyService(store, Duration.ofHours(24));
    }

    @Test
    void shouldProcessNewEvent() {
        String eventId = UUID.randomUUID().toString();
        String result = service.processOnce(eventId, () -> "processed");
        assertEquals("processed", result);
    }

    @Test
    void shouldReturnExistingResultForDuplicateEvent() {
        String eventId = UUID.randomUUID().toString();
        service.processOnce(eventId, () -> "first-result");

        IdempotencyConflictException ex = assertThrows(IdempotencyConflictException.class,
            () -> service.processOnce(eventId, () -> "second-result"));
        assertTrue(ex.getPreviousResult() instanceof String);
        assertEquals("first-result", ex.getPreviousResult());
    }

    @Test
    void shouldNotDuplicateDifferentEvents() {
        String eventA = UUID.randomUUID().toString();
        String eventB = UUID.randomUUID().toString();

        String resultA = service.processOnce(eventA, () -> "result-a");
        String resultB = service.processOnce(eventB, () -> "result-b");

        assertEquals("result-a", resultA);
        assertEquals("result-b", resultB);
    }

    @Test
    void shouldTrackProcessedKeys() {
        String eventId = UUID.randomUUID().toString();
        assertFalse(store.containsKey(eventId));

        service.processOnce(eventId, () -> "done");

        assertTrue(store.containsKey(eventId));
    }

    @Test
    void shouldRejectProcessingWhenKeyAlreadyStored() {
        String eventId = "duplicate-key";
        store.save(eventId, IdempotencyRecord.success(eventId, "stored", Instant.now().plus(Duration.ofHours(24))));

        assertThrows(IdempotencyConflictException.class,
            () -> service.processOnce(eventId, () -> "new-result"));
    }

    @Test
    void shouldProcessWhenKeyIsExpired() {
        String eventId = "expired-key";
        IdempotencyRecord expired = IdempotencyRecord.success(eventId, "old", Instant.now().minus(Duration.ofSeconds(1)));
        store.save(eventId, expired);

        String result = service.processOnce(eventId, () -> "fresh");
        assertEquals("fresh", result);
    }

    @Test
    void shouldOverwriteExpiredKey() {
        String eventId = "expired-key";
        IdempotencyRecord expired = IdempotencyRecord.success(eventId, "old", Instant.now().minus(Duration.ofSeconds(1)));
        store.save(eventId, expired);

        service.processOnce(eventId, () -> "fresh");
        IdempotencyRecord record = store.get(eventId);
        assertEquals("fresh", record.result());
    }

    @Test
    void shouldRespectTtlWindow() {
        service = new IdempotencyService(store, Duration.ofMillis(100));
        String eventId = UUID.randomUUID().toString();

        service.processOnce(eventId, () -> "within-ttl");

        assertThrows(IdempotencyConflictException.class,
            () -> service.processOnce(eventId, () -> "still-within-ttl"));
    }

    @Test
    void shouldHandleMultipleConsecutiveUniqueEvents() {
        int count = 100;
        Set<String> results = new HashSet<>();

        for (int i = 0; i < count; i++) {
            String eventId = UUID.randomUUID().toString();
            String result = service.processOnce(eventId, () -> "event-" + i);
            results.add(result);
        }

        assertEquals(100, results.size());
    }

    @Test
    void shouldNotExecuteSupplierForDuplicate() {
        String eventId = UUID.randomUUID().toString();
        List<Integer> executionCount = new ArrayList<>();

        service.processOnce(eventId, () -> {
            executionCount.add(1);
            return "first";
        });

        assertThrows(IdempotencyConflictException.class,
            () -> service.processOnce(eventId, () -> {
                executionCount.add(1);
                return "second";
            })
        );

        assertEquals(1, executionCount.size());
    }

    @Test
    void shouldStoreResultInRecord() {
        String eventId = UUID.randomUUID().toString();
        TestResult expected = new TestResult("data", 42);
        service.processOnce(eventId, () -> expected);

        IdempotencyRecord record = store.get(eventId);
        assertNotNull(record);
        assertEquals(eventId, record.key());
    }

    @Test
    void shouldThrowWhenSupplierThrows() {
        String eventId = UUID.randomUUID().toString();
        assertThrows(RuntimeException.class,
            () -> service.processOnce(eventId, () -> {
                throw new RuntimeException("processing error");
            })
        );
        assertFalse(store.containsKey(eventId));
    }

    record TestResult(String value, int number) {}

    static class InMemoryIdempotencyStore implements IdempotencyService.IdempotencyStore {
        private final Map<String, IdempotencyRecord> store = new ConcurrentHashMap<>();

        @Override
        public Optional<IdempotencyRecord> find(String key) {
            return Optional.ofNullable(store.get(key));
        }

        @Override
        public boolean putIfAbsent(String key, IdempotencyRecord record, Duration ttl) {
            IdempotencyRecord existing = store.putIfAbsent(key, record);
            return existing == null;
        }

        @Override
        public void delete(String key) {
            store.remove(key);
        }

        boolean containsKey(String key) {
            return store.containsKey(key);
        }

        IdempotencyRecord get(String key) {
            return store.get(key);
        }

        void save(String key, IdempotencyRecord record) {
            store.put(key, record);
        }
    }
}
