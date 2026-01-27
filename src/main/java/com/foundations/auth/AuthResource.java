package com.foundations.auth;

import com.foundations.audit.AuditService;
import com.foundations.security.JwtService;
import com.foundations.security.PasswordService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonValue;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.SecurityContext;
import jakarta.ws.rs.core.Context;

import java.util.*;
import com.foundations.audit.AuditContext;

@Path("/auth")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class AuthResource {

    @PersistenceContext(unitName = "foundationsPU")
    EntityManager em;

    @Inject
    PasswordService passwords;

    @Inject
    JwtService jwt;

    @Inject
    AuditService audit;

    @POST
    @Path("/login")
    public Response login(String body) {
        JsonObject in;
        try (var r = jakarta.json.Json.createReader(new java.io.StringReader(body))) {
            in = r.readObject();
        } catch (Exception e) {
            return Response.status(400).entity("{\"error\":\"BAD_JSON\"}").build();
        }

        String email = in.getString("email", "").trim().toLowerCase(Locale.ROOT);
        String password = in.getString("password", "");

        if (email.isBlank() || password.isBlank()) {
            return Response.status(400).entity("{\"error\":\"MISSING_CREDENTIALS\"}").build();
        }

        var row = (Object[]) em.createNativeQuery("""
                SELECT u.user_id, u.org_id, u.password_hash, u.status
                FROM foundations_control.users u
                WHERE u.email = ?1
        """).setParameter(1, email).getResultStream().findFirst().orElse(null);

        if (row == null) {
            audit.record("LOGIN_FAIL", "AUTH", null, null, null);
            return Response.status(401).entity("{\"error\":\"INVALID_CREDENTIALS\"}").build();
        }

        UUID userId = (UUID) row[0];
        UUID orgId = (UUID) row[1];
        String hash = (String) row[2];
        String status = (String) row[3];

        if (!"ACTIVE".equalsIgnoreCase(status) || !passwords.verify(hash, password.toCharArray())) {
            audit.record("LOGIN_FAIL", "AUTH", orgId, null, userId);
            return Response.status(401).entity("{\"error\":\"INVALID_CREDENTIALS\"}").build();
        }

        @SuppressWarnings("unchecked")
        List<String> roles = em.createNativeQuery("""
            SELECT ur.role_id
            FROM foundations_control.user_roles ur
            WHERE ur.user_id = ?1
        """).setParameter(1, userId).getResultList();

        String token = jwt.issueToken(email, Map.of(
                "user_id", userId.toString(),
                "org_id", orgId.toString(),
                "roles", roles
        ));

        audit.record("LOGIN_SUCCESS", "AUTH", orgId, null, userId);

        return Response.ok(Json.createObjectBuilder()
                .add("access_token", token)
                .add("token_type", "Bearer")
                .build())
                .build();
    }

    @GET
    @Path("/me")
    public Response me(@Context SecurityContext sc) {
        if (sc == null || sc.getUserPrincipal() == null) {
            return Response.status(401).entity(Json.createObjectBuilder()
                    .add("error", "UNAUTHORIZED")
                    .build()).build();
        }

        String email = sc.getUserPrincipal().getName();

        var roles = Json.createArrayBuilder();
        String org = null;

        if (sc.getUserPrincipal() instanceof com.foundations.security.AuthPrincipal ap) {
            org = ap.orgId() == null ? null : ap.orgId().toString();
            for (String r : ap.roles()) {
                roles.add(r);
            }
        } else {
            // fallback: we only know role checks via SecurityContext
            for (String r : new String[]{"ORG_ADMIN","MANAGER","MAIL_CLERK","AUDITOR"}) {
                if (sc.isUserInRole(r)) roles.add(r);
            }
            org = AuditContext.orgId() == null ? null : AuditContext.orgId().toString();
        }

        JsonObject json = Json.createObjectBuilder()
                .add("email", email)
                .add("orgId", org == null ? JsonValue.NULL : Json.createValue(org))
                .add("roles", roles)
                .build();

        return Response.ok(json).build();
    }

}
