package com.certiflow.shared.tenant;

public final class TenantContext {

    /** Tenant selected by the current request. */
    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();
    /** Authenticated actor for this thread. */
    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();
    /** Email of the current actor. */
    private static final ThreadLocal<String> USER_EMAIL = new ThreadLocal<>();

    private TenantContext() {
    }

    /**
     * Read the tenant for the current thread.
     *
     * @return current tenant ID or null
     */
    public static String getTenantId() {
        return TENANT_ID.get();
    }

    /**
     * Bind the current thread to a tenant.
     *
     * @param tenantId tenant identifier
     */
    public static void setTenantId(final String tenantId) {
        TENANT_ID.set(tenantId);
    }

    /**
     * Read the current actor identifier.
     *
     * @return actor ID or null
     */
    public static String getUserId() {
        return USER_ID.get();
    }

    /**
     * Set the actor for this thread.
     *
     * @param userId actor identifier
     */
    public static void setUserId(final String userId) {
        USER_ID.set(userId);
    }

    /**
     * Read the email of the current actor.
     *
     * @return actor email or null
     */
    public static String getUserEmail() {
        return USER_EMAIL.get();
    }

    /**
     * Bind the email of the current actor.
     *
     * @param email actor email
     */
    public static void setUserEmail(final String email) {
        USER_EMAIL.set(email);
    }

    /** Remove context before returning this thread to the pool. */
    public static void clear() {
        TENANT_ID.remove();
        USER_ID.remove();
        USER_EMAIL.remove();
    }

    /**
     * Run with a temporary tenant and restore it even on failure.
     *
     * @param tenantId tenant identifier
     * @param runnable work to run in the temporary context
     */
    public static void runWithTenant(
            final String tenantId,
            final Runnable runnable) {
        String previousTenantId = TENANT_ID.get();
        try {
            TENANT_ID.set(tenantId);
            runnable.run();
        } finally {
            if (previousTenantId != null) {
                TENANT_ID.set(previousTenantId);
            } else {
                TENANT_ID.remove();
            }
        }
    }

    /**
     * Run as another actor and restore the full context on exit.
     *
     * @param tenantId tenant identifier
     * @param userId actor identifier
     * @param userEmail actor email
     * @param runnable work to run in the temporary context
     */
    public static void runWithContext(
            final String tenantId,
            final String userId,
            final String userEmail,
            final Runnable runnable) {
        String prevTenantId = TENANT_ID.get();
        String prevUserId = USER_ID.get();
        String prevEmail = USER_EMAIL.get();
        try {
            TENANT_ID.set(tenantId);
            USER_ID.set(userId);
            USER_EMAIL.set(userEmail);
            runnable.run();
        } finally {
            if (prevTenantId != null) {
                TENANT_ID.set(prevTenantId);
            } else {
                TENANT_ID.remove();
            }
            if (prevUserId != null) {
                USER_ID.set(prevUserId);
            } else {
                USER_ID.remove();
            }
            if (prevEmail != null) {
                USER_EMAIL.set(prevEmail);
            } else {
                USER_EMAIL.remove();
            }
        }
    }
}
