package com.foundations.tenant;

public final class TenantContext {
    private static final ThreadLocal<String> TENANT = new ThreadLocal<>();

    public static void set(String tenantKey) { TENANT.set(tenantKey); }
    public static String get() { return TENANT.get(); }
    public static void clear() { TENANT.remove(); }

    private TenantContext() {}
}
