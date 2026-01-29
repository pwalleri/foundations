package com.maildock.api;

import com.maildock.metrics.MetricsService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonObjectBuilder;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

@Path("metrics")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class MetricsResource {

    @Inject
    MetricsService metrics;

    // No-arg ctor for CDI
    public MetricsResource() {}

    // Test-friendly ctor
    public MetricsResource(MetricsService metrics) {
        this.metrics = metrics;
    }

    @GET
    public jakarta.json.JsonObject get() {
        JsonObjectBuilder b = Json.createObjectBuilder();
        metrics.snapshot().forEach(b::add);
        return b.build();
    }
}
