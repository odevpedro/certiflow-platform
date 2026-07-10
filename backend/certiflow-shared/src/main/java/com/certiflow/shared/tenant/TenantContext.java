package com.certiflow.shared.tenant;

public final class TenantContext {

    private static final ThreadLocal<String> TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USER_EMAIL = new ThreadLocal<>();

    private TenantContext() {}

    public static String getTenantId() {
        return TENANT_ID.get();
    }

    public static void setTenantId(String tenantId) {
        TENANT_ID.set(tenantId);
    }

    public static String getUserId() {
        return USER_ID.get();
    }

    public static void setUserId(String userId) {
        USER_ID.set(userId);
    }

    public static String getUserEmail() {
        return USER_EMAIL.get();
    }

    public static void setUserEmail(String email) {
        USER_EMAIL.set(email);
    }

    public static void clear() {
        TENANT_ID.remove();
        USER_ID.remove();
        USER_EMAIL.remove();
    }

    public static void runWithTenant(String tenantId, Runnable runnable) {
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

    public static void runWithContext(String tenantId, String userId, String userEmail, Runnable runnable) {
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
