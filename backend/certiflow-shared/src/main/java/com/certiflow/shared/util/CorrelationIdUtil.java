package com.certiflow.shared.util;

import java.util.UUID;

public final class CorrelationIdUtil {

    /** Request identifier, created on first access. */
    private static final ThreadLocal<String> CORRELATION_ID =
            ThreadLocal.withInitial(
        () -> UUID.randomUUID().toString()
    );

    private CorrelationIdUtil() {
    }

    /** Generate an independent request identifier. */
    public static String generate() {
        return UUID.randomUUID().toString();
    }

    /** Read or initialize the identifier for this request. */
    public static String get() {
        return CORRELATION_ID.get();
    }

    /** Set the request identifier or clear it for blank input. */
    public static void set(final String correlationId) {
        if (correlationId == null || correlationId.isBlank()) {
            CORRELATION_ID.remove();
        } else {
            CORRELATION_ID.set(correlationId);
        }
    }

    /** Remove context before returning this thread to the pool. */
    public static void clear() {
        CORRELATION_ID.remove();
    }
}
