package com.maildock.auth;

import com.maildock.tenant.TenantContext;
import com.maildock.tenant.TenantSchema;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class UserRepository {

    @Inject DataSource ds;

    public UserRecord findByEmail(String email) {
        UUID tenantId = TenantContext.get();
        if (tenantId == null) return null;

        try (Connection c = ds.getConnection()) {
            setSearchPath(c, TenantSchema.schemaFor(tenantId));
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT id, email, password_hash, display_name, is_active FROM users WHERE email = ?"
            )) {
                ps.setString(1, email);
                try (ResultSet rs = ps.executeQuery()) {
                    if (!rs.next()) return null;
                    return new UserRecord(
                            (UUID) rs.getObject("id"),
                            rs.getString("email"),
                            rs.getString("password_hash"),
                            rs.getString("display_name"),
                            rs.getBoolean("is_active")
                    );
                }
            }
        } catch (Exception e) {
            return null;
        }
    }

    public List<String> rolesForUser(UUID userId) {
        UUID tenantId = TenantContext.get();
        if (tenantId == null) return List.of();

        List<String> roles = new ArrayList<>();
        try (Connection c = ds.getConnection()) {
            setSearchPath(c, TenantSchema.schemaFor(tenantId));
            try (PreparedStatement ps = c.prepareStatement("SELECT role_name FROM user_roles WHERE user_id = ?")) {
                ps.setObject(1, userId);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) roles.add(rs.getString(1));
                }
            }
        } catch (Exception e) {
            return List.of();
        }
        return roles;
    }

    private static void setSearchPath(Connection c, String schema) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("SET search_path TO " + schema + ", public")) {
            ps.execute();
        }
    }

    public record UserRecord(UUID id, String email, String passwordHash, String displayName, boolean active) {}
}
