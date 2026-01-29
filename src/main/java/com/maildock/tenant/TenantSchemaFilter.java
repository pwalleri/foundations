package com.maildock.tenant;

import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;

import java.util.UUID;

/**
 * Ensures JPA queries run inside the tenant schema by setting Postgres search_path for the request.
 *
 * Uses SELECT set_config(...) (read-only) so it does not require an active JTA transaction.
 */
@Provider
@ApplicationScoped
@Priority(Priorities.AUTHENTICATION + 5) // after TenantFilter, before AuthFilter / resource method
public class TenantSchemaFilter implements ContainerRequestFilter {

    @PersistenceContext
    private EntityManager em;

    @Override
    public void filter(ContainerRequestContext ctx) {
        UUID tenantId = TenantContext.get();
        if (tenantId == null) return;

        String schema = TenantSchema.schemaFor(tenantId);

        // Postgres: set_config('search_path', 'schema,public', false)
        // false = local to current transaction; in practice connections are reused so we do this per request.
        em.createNativeQuery("SELECT set_config('search_path', ?1, false)")
                .setParameter(1, schema + ",public")
                .getSingleResult();
    }
}
