package com.maildock.api;

import com.maildock.notifications.NotificationOutbox;
import com.maildock.notifications.NotificationService;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.json.Json;
import jakarta.json.JsonArrayBuilder;
import jakarta.json.JsonObject;
import jakarta.json.JsonObjectBuilder;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.UUID;

@Path("notifications")
@RequestScoped
@Produces(MediaType.APPLICATION_JSON)
public class NotificationResource {

    @Inject
    NotificationService notifications;

    @GET
    public JsonObject list(@QueryParam("status") String status,
                           @QueryParam("limit") Integer limit) {
        int lim = limit == null ? 50 : Math.max(1, Math.min(200, limit));
        List<NotificationOutbox> rows = notifications.listRecent(status, lim);

        JsonArrayBuilder a = Json.createArrayBuilder();
        for (NotificationOutbox n : rows) {
            a.add(Json.createObjectBuilder()
                    .add("id", n.getId().toString())
                    .add("status", n.getStatus().name())
                    .add("channel", n.getChannel())
                    .add("subject", n.getSubject())
                    .add("attemptCount", n.getAttemptCount())
                    .add("createdAt", n.getCreatedAt().toString()));
        }

        return Json.createObjectBuilder()
                .add("count", rows.size())
                .add("items", a)
                .build();
    }

    /**
     * Simple endpoint to enqueue a test notification.
     * Body: {"subject":"...","body":"..."}
     */
    @POST
    @Path("test")
    public JsonObject enqueueTest(JsonObject body) {
        String subject = body != null && body.containsKey("subject")
                ? body.getString("subject", "Test")
                : "Test";
        String msg = body != null && body.containsKey("body")
                ? body.getString("body", "Hello from MailDock")
                : "Hello from MailDock";

        UUID id = notifications.enqueueLog(subject, msg);
        return Json.createObjectBuilder().add("notificationId", id.toString()).build();
    }
}
