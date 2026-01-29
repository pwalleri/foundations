package com.maildock.tenant;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.core.Response;
import jakarta.inject.Inject;

import com.maildock.audit.AuditContext;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.UUID;

@Provider
@ApplicationScoped
@Priority(Priorities.AUTHENTICATION - 10)
public class TenantFilter implements ContainerRequestFilter, ContainerResponseFilter {

    public static final String HEADER = "X-Tenant-Id";
    @Inject
    AuditContext auditContext;
    private static final UUID DEFAULT_TENANT = UUID.fromString(
            "00000000-0000-0000-0000-000000000001"
    );

    @Override
    public void filter(ContainerRequestContext request) {

        String path = request.getUriInfo().getPath();

        // ✅ Allow tenantless endpoints
        if (path.startsWith("health") || path.startsWith("ready")) {
            return;
        }

        // Login is special:
        // - If client supplies X-Tenant-Id, honor it.
        // - Otherwise default to the demo tenant so the seed user can log in.
        if (path.startsWith("auth/login")) {
            String rawLoginTenant = request.getHeaderString(HEADER);
            if (rawLoginTenant == null || rawLoginTenant.isBlank()) {
                TenantContext.set(DEFAULT_TENANT);
                if (auditContext != null) auditContext.setTenantId(DEFAULT_TENANT);
                return;
            }
            try {
                UUID t = UUID.fromString(rawLoginTenant);
                TenantContext.set(t);
                if (auditContext != null) auditContext.setTenantId(t);
                return;
            } catch (IllegalArgumentException e) {
                abort(request, "Invalid tenant UUID");
                return;
            }
        }

        String raw = request.getHeaderString(HEADER);

        if (raw == null || raw.isBlank()) {
            abort(request, "Missing X-Tenant-Id header");
            return;
        }

        try {
            UUID tenantId = UUID.fromString(raw);
            TenantContext.set(tenantId);
            if (auditContext != null) auditContext.setTenantId(tenantId);
        } catch (IllegalArgumentException e) {
            abort(request, "Invalid tenant UUID");
        }
    }

    private void abort(ContainerRequestContext ctx, String msg) {
        ctx.abortWith(Response
            .status(Response.Status.BAD_REQUEST)
            .entity("{\"error\":\"" + msg + "\"}")
            .build());
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        // Thread reuse happens in application servers; always clear tenant context.
        TenantContext.clear();
        if (auditContext != null) auditContext.setTenantId(null);
    }
}
