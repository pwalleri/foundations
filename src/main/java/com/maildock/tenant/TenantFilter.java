package com.maildock.tenant;

import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.ext.Provider;
import jakarta.ws.rs.core.Response;

import java.util.UUID;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class TenantFilter implements ContainerRequestFilter {

    public static final String HEADER = "X-Tenant-Id";

    @Override
    public void filter(ContainerRequestContext request) {

        String path = request.getUriInfo().getPath();

        // ✅ Allow unauthenticated / tenantless endpoints
        if (path.startsWith("health")
                || path.startsWith("ready")
                || path.startsWith("auth/login")) {
            return;
        }

        String raw = request.getHeaderString(HEADER);

        if (raw == null || raw.isBlank()) {
            abort(request, "Missing X-Tenant-Id header");
            return;
        }

        try {
            UUID tenantId = UUID.fromString(raw);
            TenantContext.set(tenantId);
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
}
