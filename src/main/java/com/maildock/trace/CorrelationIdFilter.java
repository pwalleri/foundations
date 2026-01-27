package com.maildock.trace;

import com.maildock.audit.AuditContext;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.container.ContainerResponseFilter;
import jakarta.ws.rs.ext.Provider;

import java.util.UUID;

@Provider
@Priority(Priorities.AUTHENTICATION - 20)
public class CorrelationIdFilter implements ContainerRequestFilter, ContainerResponseFilter {

    public static final String HDR = "X-Correlation-Id";

    @Inject
    AuditContext auditContext;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String c = requestContext.getHeaderString(HDR);
        if (c == null || c.isBlank()) c = UUID.randomUUID().toString();
        requestContext.setProperty(HDR, c);
        auditContext.setCorrelationId(c);
    }

    @Override
    public void filter(ContainerRequestContext requestContext, ContainerResponseContext responseContext) {
        Object c = requestContext.getProperty(HDR);
        if (c != null) responseContext.getHeaders().putSingle(HDR, c.toString());
    }
}
