package com.maildock.auth;

import com.maildock.security.AuthPrincipal;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;

@Path("/auth")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public class AuthResource {

    @Inject
    UserRepository users;

    @Inject
    PasswordService password;

    @Inject
    JwtService jwt;

    @Inject
    AuthPrincipal principal;

    @POST
    @Path("/login")
    public Response login(JsonObject body) {
        String email = body != null ? body.getString("email", null) : null;
        String pass = body != null ? body.getString("password", null) : null;

        if (email == null || pass == null) {
            throw new WebApplicationException(
                    Response.status(400).entity("{\"error\":\"INVALID_REQUEST\"}").build()
            );
        }

        UserRepository.UserRecord u = users.findByEmail(email.trim().toLowerCase());
        if (u == null || !u.active() || !password.verify(pass, u.passwordHash())) {
            throw new WebApplicationException(
                    Response.status(401).entity("{\"error\":\"UNAUTHORIZED\"}").build()
            );
        }

        List<String> roles = users.rolesForUser(u.id());
        String token = jwt.issueToken(u.email(), roles);

        return Response.ok(Json.createObjectBuilder()
                .add("token", token)
                .add("email", u.email())
                .add("roles", Json.createArrayBuilder(roles))
                .build()
        ).build();
    }

    @GET
    @Path("/me")
    public Response me() {
        if (principal.getEmail() == null) {
            throw new WebApplicationException(
                    Response.status(401).entity("{\"error\":\"UNAUTHORIZED\"}").build()
            );
        }

        return Response.ok(Json.createObjectBuilder()
                .add("email", principal.getEmail())
                .add("roles", Json.createArrayBuilder(principal.getRoles()))
                .build()
        ).build();
    }
}
