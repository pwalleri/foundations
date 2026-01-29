package com.maildock.auth;

import com.maildock.audit.AuditContext;
import com.maildock.security.AuthPrincipal;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.UriInfo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class AuthFilterTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private AuthFilter filter;
    private JwtService jwt;
    private AuthPrincipal principal;
    private AuditContext audit;

    @BeforeEach
    void setup() {
        System.setProperty("MAILDOCK_JWT_SECRET", SECRET);

        jwt = new JwtService();
        principal = new AuthPrincipal();
        audit = new AuditContext();

        // ✅ constructor injection (no reflection, no CDI tricks)
        filter = new AuthFilter(jwt, principal, audit);
    }

    @Test
    void allowsLoginWithoutAuthorizationHeader() {
        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uri = mock(UriInfo.class);

        when(ctx.getUriInfo()).thenReturn(uri);
        when(uri.getPath()).thenReturn("auth/login");

        assertDoesNotThrow(() -> filter.filter(ctx));

        verify(ctx, never()).getHeaderString("Authorization");
        verify(ctx, never()).abortWith(any());
        verify(ctx, never()).setSecurityContext(any());
    }

    @Test
    void blocksProtectedEndpointWithoutAuthorizationHeader() {
        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uri = mock(UriInfo.class);

        when(ctx.getUriInfo()).thenReturn(uri);
        when(uri.getPath()).thenReturn("auth/me");
        when(ctx.getHeaderString("Authorization")).thenReturn(null);

        ArgumentCaptor<Response> responseCaptor =
                ArgumentCaptor.forClass(Response.class);

        assertDoesNotThrow(() -> filter.filter(ctx));

        verify(ctx).abortWith(responseCaptor.capture());

        Response r = responseCaptor.getValue();
        assertEquals(401, r.getStatus());
        assertEquals("application/json", r.getMediaType().toString());
        assertEquals("{\"error\":\"UNAUTHORIZED\"}", r.getEntity());
    }

    @Test
    void bindsPrincipalAndSecurityContextOnValidBearerToken() {
        String token = jwt.issueToken(
                "admin@demo.com",
                List.of("ORG_ADMIN", "AUDITOR")
        );

        ContainerRequestContext ctx = mock(ContainerRequestContext.class);
        UriInfo uri = mock(UriInfo.class);
        SecurityContext existing = mock(SecurityContext.class);

        when(ctx.getUriInfo()).thenReturn(uri);
        when(uri.getPath()).thenReturn("auth/me");
        when(ctx.getHeaderString("Authorization")).thenReturn("Bearer " + token);
        when(ctx.getSecurityContext()).thenReturn(existing);
        when(existing.isSecure()).thenReturn(false);

        ArgumentCaptor<SecurityContext> scCap =
                ArgumentCaptor.forClass(SecurityContext.class);

        assertDoesNotThrow(() -> filter.filter(ctx));

        // principal populated
        assertEquals("admin@demo.com", principal.getEmail());
        assertTrue(principal.getRoles().contains("ORG_ADMIN"));
        assertTrue(principal.getRoles().contains("AUDITOR"));

        // audit context populated
        assertEquals("admin@demo.com", audit.getActorEmail());
        assertNotNull(audit.getActorRoles());

        // security context bound
        verify(ctx).setSecurityContext(scCap.capture());
        SecurityContext sc = scCap.getValue();

        assertEquals("admin@demo.com", sc.getUserPrincipal().getName());
        assertTrue(sc.isUserInRole("ORG_ADMIN"));
        assertFalse(sc.isUserInRole("NOPE"));
        assertEquals("Bearer", sc.getAuthenticationScheme());
    }
}
