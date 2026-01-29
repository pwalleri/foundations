package com.maildock.auth;

import com.maildock.audit.AuditContext;
import com.maildock.metrics.MetricsService;
import com.maildock.security.AuthPrincipal;
import io.jsonwebtoken.Claims;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.util.List;

@Provider
@Priority(Priorities.AUTHENTICATION) // runs AFTER TenantFilter, BEFORE container auth
public class AuthFilter implements ContainerRequestFilter {

    /**
     * NOTE: Intentionally non-final so unit tests can inject via reflection
     * (CDI will inject in-container).
     */
    @Inject
    JwtService jwt;

    @Inject
    AuthPrincipal principal;

    @Inject
    AuditContext auditContext;

    @Inject
    MetricsService metrics;

    // CDI-friendly constructor
    @Inject
    public AuthFilter(JwtService jwt, AuthPrincipal principal, AuditContext auditContext) {
        this.jwt = jwt;
        this.principal = principal;
        this.auditContext = auditContext;
    }

    // No-arg constructor for CDI proxies
    public AuthFilter() {
    }

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();

        // Allow unauthenticated endpoints
        if (path.startsWith("auth/login")
                || path.startsWith("health")
                || path.startsWith("ready")) {
            return;
        }

        String auth = ctx.getHeaderString("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            if (metrics != null) metrics.inc("auth_failures_total");
            abort(ctx);
            return;
        }

        String token = auth.substring("Bearer ".length());

        Claims claims;
        try {
            claims = jwt.parse(token);
        } catch (Exception e) {
            abort(ctx);
            return;
        }

        // Populate principal
        principal.setEmail(claims.getSubject());

        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        principal.setRoles(roles != null ? roles : List.of());

        if (metrics != null) metrics.inc("auth_success_total");

        // Populate audit context
        auditContext.setActorEmail(principal.getEmail());
        auditContext.setActorRoles(principal.getRoles());

        // Bind SecurityContext (Jakarta EE standard)
        SecurityContext existing = ctx.getSecurityContext();
        ctx.setSecurityContext(new SecurityContext() {

            @Override
            public java.security.Principal getUserPrincipal() {
                return () -> principal.getEmail();
            }

            @Override
            public boolean isUserInRole(String role) {
                return principal.getRoles().contains(role);
            }

            @Override
            public boolean isSecure() {
                return existing != null && existing.isSecure();
            }

            @Override
            public String getAuthenticationScheme() {
                return "Bearer";
            }
        });
    }

    private void abort(ContainerRequestContext ctx) {
        if (metrics != null) {
            metrics.inc("auth_failures_total");
        }
        ctx.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                .type("application/json")
                .entity("{\"error\":\"UNAUTHORIZED\"}")
                .build());
    }
}
