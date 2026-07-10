package com.certiflow.domain.service;

import java.util.List;

public final class TenantContext {

    private static final ThreadLocal<String> currentTenant = new ThreadLocal<>();
    private static final ThreadLocal<String> currentUser = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> currentUserRoles = new ThreadLocal<>();

    private TenantContext() {}

    public static void setTenant(String tenantId) {
        currentTenant.set(tenantId);
    }

    public static String getTenant() {
        return currentTenant.get();
    }

    public static void setUser(String userId) {
        currentUser.set(userId);
    }

    public static String getUser() {
        return currentUser.get();
    }

    public static void setUserRoles(List<String> roles) {
        currentUserRoles.set(roles);
    }

    public static List<String> getUserRoles() {
        return currentUserRoles.get();
    }

    public static void clear() {
        currentTenant.remove();
        currentUser.remove();
        currentUserRoles.remove();
    }

    public static void executeWithTenant(Runnable runnable, String tenantId, String userId) {
        String previousTenant = currentTenant.get();
        String previousUser = currentUser.get();
        List<String> previousRoles = currentUserRoles.get();
        try {
            setTenant(tenantId);
            setUser(userId);
            runnable.run();
        } finally {
            if (previousTenant != null) {
                setTenant(previousTenant);
            } else {
                currentTenant.remove();
            }
            if (previousUser != null) {
                setUser(previousUser);
            } else {
                currentUser.remove();
            }
            if (previousRoles != null) {
                setUserRoles(previousRoles);
            } else {
                currentUserRoles.remove();
            }
        }
    }
}
