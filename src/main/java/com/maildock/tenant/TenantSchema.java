package com.maildock.tenant;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.UUID;

/**
 * Utility helpers for mapping a tenant UUID to its Postgres schema name.
 *
 * MailDock multi-tenancy (current baseline): schema-per-tenant.
 *
 * Schema naming rule: {@code t_} + tenant UUID with dashes removed.
 * Example: 00000000-0000-0000-0000-000000000001 -> t_00000000000000000000000000000001
 */
public final class TenantSchema {

    private TenantSchema() {}

    public static String schemaFor(UUID tenantId) {
        if (tenantId == null) throw new IllegalArgumentException("tenantId is required");
        return "t_" + tenantId.toString().replace("-", "");
    }

    /**
     * Sets the connection search_path for the current transaction.
     * Safe to call repeatedly.
     */
    public static void setSearchPath(Connection c, String schema) {
        if (schema == null || schema.isBlank()) return;
        try (PreparedStatement ps = c.prepareStatement("SET search_path TO " + schema)) {
            ps.execute();
        } catch (Exception e) {
            throw new RuntimeException("Failed setting search_path to: " + schema, e);
        }
    }
}
