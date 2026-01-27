package com.foundations.audit;

import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

/**
 * Automatic HTTP audit trail for API requests.
 *
 * - Ensures correlation id exists (and echoes it via response header).
 * - Records a single AUDIT HTTP entry for each API request (excluding liveness endpoints).
 * - Clears {@link AuditContext} at end of request to avoid thread reuse leaks.
 */
@Provider
@Priority(Priorities.USER)
public class AuditHttpFilter implements ContainerRequestFilter, ContainerResponseFilter {

    private static final String P_START_NANOS = "foundations.audit.startNanos";
    private static final String P_METHOD = "foundations.audit.method";
    private static final String P_PATH = "foundations.audit.path";

    private static final Set<String> IGNORE_PATHS = Set.of(
            "/api/health",
            "/api/ready"
    );

    @Inject
    AuditService audit;

    @Override
    public void filter(ContainerRequestContext requestContext) throws IOException {
        String inbound = requestContext.getHeaderString("X-Correlation-Id");
        UUID cid = tryUuid(inbound);
        if (cid != null) {
            AuditContext.setCorrelationId(cid);
        } else {
            AuditContext.correlationId(); // generate + store
        }

        // Capture tenant early (even if unauthenticated)
        if (AuditContext.orgId() == null) {
            String tid = requestContext.getHeaderString("X-Tenant-Id");
            if (tid != null && !tid.isBlank()) {
                try { AuditContext.setOrgId(UUID.fromString(tid.trim())); }
                catch (Exception ignored) {}
            }
        }

        requestContext.setProperty(P_START_NANOS, System.nanoTime());
        requestContext.setProperty(P_METHOD, requestContext.getMethod());

        String path = requestContext.getUriInfo().getPath(false);
        if (!path.startsWith("/")) path = "/" + path;
        requestContext.setProperty(P_PATH, path);
    }

    @Override
    public void filter(ContainerRequestContext req, ContainerResponseContext res) throws IOException {
        try {
            String path = (String) req.getProperty(P_PATH);
            String method = (String) req.getProperty(P_METHOD);
            if (path == null || method == null) return;

            if (!path.startsWith("/api/")) return;
            if (IGNORE_PATHS.contains(path)) return;
            if ("OPTIONS".equalsIgnoreCase(method)) return;

            Integer status = res.getStatus();

            String ip = firstNonBlank(
                    req.getHeaderString("X-Forwarded-For"),
                    req.getHeaderString("X-Real-IP")
            );

            String ua = req.getHeaderString("User-Agent");

            audit.recordHttp(method, path, status, ip, ua, null);

            UUID cid = AuditContext.correlationId();
            if (cid != null) res.getHeaders().putSingle("X-Correlation-Id", cid.toString());
        } finally {
            AuditContext.clear();
        }
    }

    private static UUID tryUuid(String s) {
        if (s == null || s.isBlank()) return null;
        try { return UUID.fromString(s.trim()); }
        catch (Exception ignored) { return null; }
    }

    private static String firstNonBlank(String... vals) {
        if (vals == null) return null;
        for (String v : vals) {
            if (v != null && !v.isBlank()) return v.trim();
        }
        return null;
    }
}
