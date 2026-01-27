package com.maildock.audit;

import com.maildock.security.AuthPrincipal;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

import java.util.UUID;

@Provider
@Priority(Priorities.USER)
public class AuditHttpFilter implements ContainerRequestFilter, ContainerResponseFilter {

    @Inject AuditService audit;
    @Inject AuditContext ctx;
    @Inject AuthPrincipal principal;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        // no-op: we log on response
    }

    @Override
    public void filter(ContainerRequestContext req, ContainerResponseContext res) {
        try {
            ctx.setActorEmail(principal.getEmail());
            ctx.setActorRoles(principal.getRoles());
        } catch (Exception ignore) {}

        String detail = Json.createObjectBuilder()
                .add("note", "http")
                .build()
                .toString();

        String path = req.getUriInfo() != null ? req.getUriInfo().getPath() : null;

        audit.log(new AuditService.AuditEvent(
                UUID.randomUUID(),
                ctx.getTenantId(),
                ctx.getCorrelationId(),
                ctx.getActorEmail(),
                ctx.getActorRoles(),
                "HTTP",
                req.getMethod(),
                path,
                res.getStatus(),
                req.getHeaderString("X-Forwarded-For"),
                req.getHeaderString("User-Agent"),
                detail
        ));
    }
}
