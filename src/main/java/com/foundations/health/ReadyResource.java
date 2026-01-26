package com.foundations.health;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/ready")
@Produces(MediaType.APPLICATION_JSON)
public class ReadyResource {

    @GET
    public String ready() {
        return "{\"status\":\"READY\"}";
    }
}
