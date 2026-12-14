package com.nexora.tenant;

import java.util.Collections;
import java.util.List;

public class TenantContext {

    private static final ThreadLocal<Long> CURRENT_TENANT_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_TENANT_SUBDOMAIN = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> CURRENT_USER_TENANT_IDS = new ThreadLocal<>();
    private static final ThreadLocal<String> CURRENT_USER_ROLE = new ThreadLocal<>();
    private static final ThreadLocal<List<String>> CURRENT_USER_PERMISSIONS = new ThreadLocal<>();

    private TenantContext() {}

    public static Long getCurrentTenantId() {
        return CURRENT_TENANT_ID.get();
    }

    public static void setCurrentTenantId(Long tenantId) {
        CURRENT_TENANT_ID.set(tenantId);
    }

    public static String getCurrentTenantSubdomain() {
        return CURRENT_TENANT_SUBDOMAIN.get();
    }

    public static void setCurrentTenantSubdomain(String subdomain) {
        CURRENT_TENANT_SUBDOMAIN.set(subdomain);
    }

    public static List<String> getCurrentUserTenantIds() {
        List<String> ids = CURRENT_USER_TENANT_IDS.get();
        return ids != null ? ids : Collections.emptyList();
    }

    public static void setCurrentUserTenantIds(List<String> tenantIds) {
        CURRENT_USER_TENANT_IDS.set(tenantIds);
    }

    public static String getCurrentUserRole() {
        return CURRENT_USER_ROLE.get();
    }

    public static void setCurrentUserRole(String role) {
        CURRENT_USER_ROLE.set(role);
    }

    public static List<String> getCurrentUserPermissions() {
        List<String> perms = CURRENT_USER_PERMISSIONS.get();
        return perms != null ? perms : Collections.emptyList();
    }

    public static void setCurrentUserPermissions(List<String> permissions) {
        CURRENT_USER_PERMISSIONS.set(permissions);
    }

    public static void clear() {
        CURRENT_TENANT_ID.remove();
        CURRENT_TENANT_SUBDOMAIN.remove();
        CURRENT_USER_TENANT_IDS.remove();
        CURRENT_USER_ROLE.remove();
        CURRENT_USER_PERMISSIONS.remove();
    }

    public static boolean hasTenantAccess(Long tenantId) {
        List<String> tenantIds = getCurrentUserTenantIds();
        return tenantIds != null && tenantIds.contains(tenantId.toString());
    }
}