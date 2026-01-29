package com.maildock.auth;

import com.maildock.tenant.TenantContext;
import com.maildock.tenant.TenantSchema;
import com.maildock.tenant.TenantMigrator;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class UserRepository {

    @Inject
    DataSource ds;

    @Inject
    TenantMigrator migrator;

    /**
     * Lightweight projection used by AuthResource.
     */
    public record UserRecord(UUID id, String email, String passwordHash, boolean active) {}

    public UserRecord findByEmail(String email) {
        if (email == null) return null;

        UUID tenantId = TenantContext.get();
        if (tenantId == null) {
            // Caller should have set a tenant (TenantFilter defaults login to demo tenant).
            return null;
        }

        String schema = TenantSchema.schemaFor(tenantId);

        // Try once; if we hit a missing-schema/table situation in dev/demo, migrate then retry once.
        try {
            return findByEmailOnce(schema, email);
        } catch (SQLException first) {
            if (migrator != null && migrator.autoMigrateEnabled() && looksLikeMissingRelation(first)) {
                migrator.migrate(tenantId);
                try {
                    return findByEmailOnce(schema, email);
                } catch (SQLException second) {
                    throw new RuntimeException("DB query failed after auto-migrate", second);
                }
            }
            throw new RuntimeException("DB query failed", first);
        }
    }

    private UserRecord findByEmailOnce(String schema, String email) throws SQLException {
        try (Connection c = ds.getConnection()) {
            TenantSchema.setSearchPath(c, schema);
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, email, password_hash, is_active FROM users WHERE lower(email)=?"
            )) {
                ps.setString(1, email.trim().toLowerCase());
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    return new UserRecord(
                            (UUID) rs.getObject("id"),
                            rs.getString("email"),
                            rs.getString("password_hash"),
                            rs.getBoolean("is_active")
                    );
                }
            }
        }
    }

    private boolean looksLikeMissingRelation(SQLException e) {
        // PostgreSQL: 42P01 undefined_table; 3F000 invalid_schema_name
        String state = e.getSQLState();
        if ("42P01".equals(state) || "3F000".equals(state)) return true;
        String msg = e.getMessage();
        return msg != null && msg.toLowerCase().contains("does not exist");
    }

    public List<String> rolesForUser(UUID userId) {
        if (userId == null) return List.of();

        UUID tenantId = TenantContext.get();
        if (tenantId == null) return List.of();

        String schema = TenantSchema.schemaFor(tenantId);

        List<String> roles = new ArrayList<>();
        try (Connection c = ds.getConnection()) {
            TenantSchema.setSearchPath(c, schema);
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT role_name FROM user_roles WHERE user_id=? ORDER BY role_name"
            )) {
                ps.setObject(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        roles.add(rs.getString(1));
                    }
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("DB query failed", e);
        }
        return roles;
    }
}
