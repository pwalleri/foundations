package com.maildock.auth;

import com.maildock.audit.AuditContext;
import com.maildock.security.AuthPrincipal;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.util.List;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class AuthFilter implements ContainerRequestFilter {

    /**
     * NOTE: Intentionally non-final so unit tests can inject via reflection
     * (CDI will inject in-container).
     */
    JwtService jwt;
    AuthPrincipal principal;
    AuditContext auditContext;

    // Constructor injection (CDI-friendly + testable)
    public AuthFilter(JwtService jwt, AuthPrincipal principal, AuditContext auditContext) {
        this.jwt = jwt;
        this.principal = principal;
        this.auditContext = auditContext;
    }

    // No-arg constructor for CDI proxies / frameworks
    public AuthFilter() {
        // CDI / tests will set fields
    }

    @Override
    public void filter(ContainerRequestContext ctx) {
        String path = ctx.getUriInfo().getPath();

        // Allow login endpoint
        // Allow unauthenticated endpoints
if (path.startsWith("auth/login")
        || path.startsWith("health")
        || path.startsWith("ready")) {
    return;
}


        String auth = ctx.getHeaderString("Authorization");
        if (auth == null || auth.isBlank()) {
            // Keep it standard JAX-RS; unit tests provide RuntimeDelegate via test deps.
            throw new WebApplicationException("Missing Authorization header", Response.Status.UNAUTHORIZED);
        }

        if (!auth.startsWith("Bearer ")) {
            throw new WebApplicationException("Invalid Authorization header", Response.Status.UNAUTHORIZED);
        }

        String token = auth.substring("Bearer ".length());
        var claims = jwt.parse(token);

        principal.setEmail(claims.getSubject());

        @SuppressWarnings("unchecked")
        List<String> roles = claims.get("roles", List.class);
        principal.setRoles(roles != null ? roles : List.of());

        auditContext.setActorEmail(principal.getEmail());
        auditContext.setActorRoles(principal.getRoles());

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
}
