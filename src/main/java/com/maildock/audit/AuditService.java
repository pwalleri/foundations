package com.maildock.audit;

import com.maildock.tenant.TenantContext;
import com.maildock.tenant.TenantSchema;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class AuditService {

    @Inject
    DataSource ds;

    public void log(AuditEvent e) {
        UUID tenantId = (e.tenantId() != null) ? e.tenantId() : TenantContext.get();

        try (Connection c = ds.getConnection()) {
            if (tenantId != null) setSearchPath(c, TenantSchema.schemaFor(tenantId));

            try (PreparedStatement ps = c.prepareStatement(
                    "INSERT INTO audit_events(id, tenant_id, correlation_id, actor_email, actor_roles, event_type, method, path, status, remote_addr, user_agent, detail) " +
                    "VALUES (?,?,?,?,?,?,?,?,?,?,?,?::jsonb)"
            )) {
                ps.setObject(1, e.id());
                ps.setObject(2, tenantId);
                ps.setString(3, e.correlationId());
                ps.setString(4, e.actorEmail());
                ps.setArray(5, e.actorRoles() == null ? null : c.createArrayOf("text", e.actorRoles().toArray()));
                ps.setString(6, e.eventType());
                ps.setString(7, e.method());
                ps.setString(8, e.path());
                if (e.status() != null) ps.setInt(9, e.status()); else ps.setObject(9, null);
                ps.setString(10, e.remoteAddr());
                ps.setString(11, e.userAgent());
                ps.setString(12, e.detailJson());
                ps.executeUpdate();
            }
        } catch (Exception ignore) {
            // audit must never break a request
        }
    }

    private static void setSearchPath(Connection c, String schema) throws Exception {
        try (PreparedStatement ps = c.prepareStatement("SET search_path TO " + schema + ", public")) {
            ps.execute();
        }
    }

    public record AuditEvent(
            UUID id,
            UUID tenantId,
            String correlationId,
            String actorEmail,
            List<String> actorRoles,
            String eventType,
            String method,
            String path,
            Integer status,
            String remoteAddr,
            String userAgent,
            String detailJson
    ) {}
}
