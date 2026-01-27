package com.foundations.audit;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

/**
 * Audit persistence.
 *
 * Writes to foundations_audit.audit_events (schema created by Flyway).
 *
 * Build 1.1 adds optional HTTP metadata columns. Existing inserts remain valid.
 */
@ApplicationScoped
public class AuditService {

    @PersistenceContext(unitName = "foundationsPU")
    EntityManager em;

    /**
     * Explicit audit event (legacy signature).
     */
    @Transactional
    public void record(String action, String resource, UUID orgId, UUID tenantId, UUID userId) {
        em.createNativeQuery("""
            INSERT INTO foundations_audit.audit_events
            (audit_id, occurred_at, org_id, tenant_id, user_id, action, resource, correlation_id)
            VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8)
        """)
        .setParameter(1, UUID.randomUUID())
        .setParameter(2, OffsetDateTime.now())
        .setParameter(3, orgId)
        .setParameter(4, tenantId)
        .setParameter(5, userId)
        .setParameter(6, action)
        .setParameter(7, resource)
        .setParameter(8, AuditContext.correlationId())
        .executeUpdate();
    }

    /**
     * Convenience: use thread-local context (org/user) if available.
     */
    @Transactional
    public void record(String action, String resource) {
        record(action, resource, AuditContext.orgId(), null, AuditContext.actorUserId());
    }

    /**
     * Record one audit row per HTTP request (excluding liveness endpoints by filter).
     *
     * @param detailsJson JSON string stored in jsonb column (nullable)
     */
    @Transactional
    public void recordHttp(String method,
                           String path,
                           Integer status,
                           String remoteIp,
                           String userAgent,
                           String detailsJson) {

        em.createNativeQuery("""
            INSERT INTO foundations_audit.audit_events
            (audit_id, occurred_at, org_id, tenant_id, user_id, action, resource, correlation_id,
             http_method, http_path, http_status, remote_ip, user_agent, details)
            VALUES (?1, ?2, ?3, ?4, ?5, ?6, ?7, ?8,
                    ?9, ?10, ?11, ?12, ?13, CAST(?14 AS jsonb))
        """)
        .setParameter(1, UUID.randomUUID())
        .setParameter(2, OffsetDateTime.now())
        .setParameter(3, AuditContext.orgId())
        .setParameter(4, null)
        .setParameter(5, AuditContext.actorUserId())
        .setParameter(6, "HTTP")
        .setParameter(7, "API")
        .setParameter(8, AuditContext.correlationId())
        .setParameter(9, method)
        .setParameter(10, path)
        .setParameter(11, status)
        .setParameter(12, remoteIp)
        .setParameter(13, userAgent)
        .setParameter(14, detailsJson)
        .executeUpdate();
    }
}
