package com.maildock.api;

import jakarta.enterprise.context.RequestScoped;
import jakarta.json.Json;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.time.OffsetDateTime;

@Path("/health")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class HealthResource {

    @GET
    public String get() {
        return Json.createObjectBuilder()
                .add("status", "OK")
                .add("service", "maildock")
                .add("timestamp", OffsetDateTime.now().toString())
                .build()
                .toString();
    }
}
