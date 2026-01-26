package com.foundations.audit;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.time.OffsetDateTime;
import java.util.UUID;

@ApplicationScoped
public class AuditService {

    @PersistenceContext(unitName = "foundationsPU")
    EntityManager em;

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
}
