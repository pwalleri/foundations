package com.maildock.api;

import com.maildock.audit.AuditContext;
import com.maildock.audit.AuditService;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

import java.util.UUID;

@Provider
public class JsonExceptionMapper implements ExceptionMapper<Throwable> {

    @Inject AuditService audit;
    @Inject AuditContext ctx;

    @Override
    public Response toResponse(Throwable ex) {
        if (ex instanceof WebApplicationException wae) {
            return wae.getResponse();
        }

        String detail = Json.createObjectBuilder()
                .add("type", ex.getClass().getSimpleName())
                .build()
                .toString();

        audit.log(new AuditService.AuditEvent(
                UUID.randomUUID(),
                ctx.getTenantId(),
                ctx.getCorrelationId(),
                ctx.getActorEmail(),
                ctx.getActorRoles(),
                "ERROR",
                null,
                null,
                500,
                null,
                null,
                detail
        ));

        return Response.status(500)
                .entity(Json.createObjectBuilder().add("error", "INTERNAL_ERROR").build().toString())
                .build();
    }
}
