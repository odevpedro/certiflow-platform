package com.certiflow.shared.util;

import java.util.UUID;

public final class CorrelationIdUtil {

    private static final ThreadLocal<String> CORRELATION_ID = ThreadLocal.withInitial(
        () -> UUID.randomUUID().toString()
    );

    private CorrelationIdUtil() {}

    public static String generate() {
        return UUID.randomUUID().toString();
    }

    public static String get() {
        return CORRELATION_ID.get();
    }

    public static void set(String correlationId) {
        if (correlationId == null || correlationId.isBlank()) {
            CORRELATION_ID.remove();
        } else {
            CORRELATION_ID.set(correlationId);
        }
    }

    public static void clear() {
        CORRELATION_ID.remove();
    }
}
