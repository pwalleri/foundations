package com.maildock.security;

import com.maildock.auth.JwtService;
import io.jsonwebtoken.Claims;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.security.enterprise.AuthenticationStatus;
import jakarta.security.enterprise.authentication.mechanism.http.HttpAuthenticationMechanism;
import jakarta.security.enterprise.authentication.mechanism.http.HttpMessageContext;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Bridges Bearer JWT auth into container security so @RolesAllowed works reliably on Payara.
 *
 * Behavior:
 * - If Authorization header is missing, do nothing (JAX-RS AuthFilter returns JSON 401).
 * - If Bearer token is present and valid, notify container about login + roles.
 */
@ApplicationScoped
public class JwtHttpAuthenticationMechanism implements HttpAuthenticationMechanism {

    @Inject
    JwtService jwt;

    @Override
    public AuthenticationStatus validateRequest(
            HttpServletRequest request,
            HttpServletResponse response,
            HttpMessageContext context) {

        String uri = request.getRequestURI();
        if (uri != null && (uri.endsWith("/auth/login") || uri.contains("/health") || uri.contains("/ready"))) {
            return context.doNothing();
        }

        String auth = request.getHeader("Authorization");
        if (auth == null || !auth.startsWith("Bearer ")) {
            return context.doNothing();
        }

        String token = auth.substring("Bearer ".length());

        try {
            Claims claims = jwt.parse(token);
            String subject = claims.getSubject();

            @SuppressWarnings("unchecked")
            List<String> roles = claims.get("roles", List.class);

            Set<String> roleSet = new HashSet<>();
            if (roles != null) roleSet.addAll(roles);

            return context.notifyContainerAboutLogin(subject, roleSet);
        } catch (Exception ignored) {
            return context.doNothing();
        }
    }
}
