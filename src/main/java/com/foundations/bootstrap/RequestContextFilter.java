package com.foundations.bootstrap;

import com.foundations.audit.AuditContext;
import com.foundations.tenant.TenantContext;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

import java.util.UUID;

@Provider
@Priority(Priorities.HEADER_DECORATOR)
public class RequestContextFilter implements ContainerRequestFilter, ContainerResponseFilter {

    public static final String HDR_TENANT = "X-Tenant-Key";
    public static final String HDR_CORR = "X-Correlation-Id";

    @Override
    public void filter(ContainerRequestContext requestContext) {
        // Correlation id
        String corr = requestContext.getHeaderString(HDR_CORR);
        if (corr != null && !corr.isBlank()) {
            try {
                UUID parsed = UUID.fromString(corr.trim());
                // set fixed correlation id
                // (AuditContext lazily creates; so prime it)
                // we prime by calling correlationId then overwriting threadlocal via reflection? nope.
                // Simple: store as property and use in AuditService/filters.
                requestContext.setProperty(HDR_CORR, parsed);
            } catch (IllegalArgumentException ignored) {
                // fall back to generated
            }
        }

        // Tenant key (default dev)
        String tenant = requestContext.getHeaderString(HDR_TENANT);
        TenantContext.set((tenant == null || tenant.isBlank()) ? "dev" : tenant.trim());

        // ensure correlation generated
        AuditContext.correlationId();
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        responseContext.getHeaders().putSingle(HDR_CORR, AuditContext.correlationId().toString());
        try {
            TenantContext.clear();
            AuditContext.clear();
        } catch (Exception ignored) {}
    }
}
