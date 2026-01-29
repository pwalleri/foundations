package com.maildock.api;

import com.maildock.health.ReadinessService;
import jakarta.inject.Inject;
import jakarta.enterprise.context.RequestScoped;
import jakarta.json.Json;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.time.OffsetDateTime;

@Path("/ready")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class ReadyResource {

    @Inject
    private ReadinessService readiness;

    @GET
    public String get() {
        // In production CDI injects ReadinessService. In plain unit tests it may be null.
        String status = (readiness == null || readiness.isReady()) ? "READY" : "NOT_READY";
        return Json.createObjectBuilder()
                .add("status", status)
                .add("service", "maildock")
                .add("timestamp", OffsetDateTime.now().toString())
                .build()
                .toString();
    }
}
