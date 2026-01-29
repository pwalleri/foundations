package com.maildock.api;

import jakarta.json.Json;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("/meta")
@Produces(MediaType.APPLICATION_JSON)
public class MetaResource {

    @GET
    @Path("/version")
    public String version() {
        String v = MetaResource.class.getPackage().getImplementationVersion();
        if (v == null || v.isBlank()) v = "dev";
        return Json.createObjectBuilder()
                .add("service", "maildock")
                .add("version", v)
                .build()
                .toString();
    }
}
