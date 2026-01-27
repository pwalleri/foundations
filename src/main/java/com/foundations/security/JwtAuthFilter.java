package com.foundations.security;

import com.foundations.audit.AuditContext;
import jakarta.annotation.Priority;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.ext.Provider;

import java.security.Principal;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

@Provider
@Priority(Priorities.AUTHENTICATION)
public class JwtAuthFilter implements ContainerRequestFilter {

    @jakarta.inject.Inject
    JwtService jwtService;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        // Allow unauthenticated endpoints
        if (path.startsWith("health") || path.startsWith("ready") || path.startsWith("auth/login")) {
            return;
        }

        String auth = requestContext.getHeaderString("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            abort(requestContext);
            return;
        }

        String token = auth.substring("Bearer ".length()).trim();
        try {
            var claims = jwtService.parseAndVerify(token);

            UUID userId = UUID.fromString(Objects.toString(claims.getClaim("user_id"), ""));
            UUID orgId = UUID.fromString(Objects.toString(claims.getClaim("org_id"), ""));
            @SuppressWarnings("unchecked")
            List<String> roles = (List<String>) claims.getClaim("roles");

            AuthPrincipal principal = new AuthPrincipal(userId, orgId, claims.getSubject(), roles == null ? List.of() : roles);
            AuditContext.setActor(principal.userId(), principal.orgId(), principal.getName());

            SecurityContext sc = new SecurityContext() {
                @Override public Principal getUserPrincipal() { return principal; }
                @Override public boolean isUserInRole(String role) { return principal.roles().contains(role); }
                @Override public boolean isSecure() { return requestContext.getUriInfo().getRequestUri().getScheme().equals("https"); }
                @Override public String getAuthenticationScheme() { return "Bearer"; }
            };
            requestContext.setSecurityContext(sc);
            // Ensure correlation exists
            AuditContext.correlationId();
        } catch (Exception e) {
            abort(requestContext);
        }
    }

    private void abort(ContainerRequestContext ctx) {
        ctx.abortWith(jakarta.ws.rs.core.Response.status(401)
                .entity("{\"error\":\"UNAUTHORIZED\"}")
                .build());
    }
}
