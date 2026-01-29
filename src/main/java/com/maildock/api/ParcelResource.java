package com.maildock.api;

import com.maildock.domain.Parcel;
import com.maildock.domain.ParcelEvent;
import com.maildock.api.dto.ParcelDTO;
import com.maildock.service.ParcelService;
import com.maildock.security.Roles;

import jakarta.annotation.security.RolesAllowed;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.*;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Path("/parcels")
@Consumes(MediaType.APPLICATION_JSON)
@Produces(MediaType.APPLICATION_JSON)
@RequestScoped
public class ParcelResource {

    @Inject
    private ParcelService parcels;

    // --------------------------------------------------
    // CREATE
    // --------------------------------------------------
    @POST
    @RolesAllowed({ Roles.ORG_ADMIN, Roles.MAIL_CLERK })
    public Response create(Map<String, String> body) {

        String carrier = body.get("carrier");
        String recipient = body.get("recipient");
        String tracking = body.get("trackingNumber");

        if (carrier == null || carrier.isBlank()) {
            throw new BadRequestException("carrier is required");
        }
        if (recipient == null || recipient.isBlank()) {
            recipient = "UNKNOWN";
        }

        Parcel parcel = parcels.createParcel(carrier, recipient, tracking);

        return Response.status(Response.Status.CREATED)
                .entity(Map.of(
                        "parcelId", parcel.getId(),
                        "status", parcel.getStatus()
                ))
                .build();
    }

    // --------------------------------------------------
    // LIST
    // --------------------------------------------------
    @GET
    @RolesAllowed({
        Roles.ORG_ADMIN,
        Roles.MAIL_CLERK,
        Roles.MANAGER,
        Roles.AUDITOR
    })
    public List<ParcelDTO> list() {
        return parcels.listParcels().stream()
            .map(p -> new ParcelDTO(
                p.getId(),
                p.getCarrier(),
                p.getRecipient(),
                p.getStatus()
            ))
            .toList();
    }

    // --------------------------------------------------
    // GET BY ID
    // --------------------------------------------------
    @GET
    @Path("/{id}")
    @RolesAllowed({
        Roles.ORG_ADMIN,
        Roles.MAIL_CLERK,
        Roles.MANAGER,
        Roles.AUDITOR
    })
    public ParcelDTO get(@PathParam("id") UUID id) {
        Parcel p = parcels.findParcel(id);
        if (p == null) {
            throw new NotFoundException("Parcel not found");
        }
        return new ParcelDTO(
            p.getId(),
            p.getCarrier(),
            p.getRecipient(),
            p.getStatus()
        );
    }

    // --------------------------------------------------
    // MARK DELIVERED
    // --------------------------------------------------
    @POST
    @Path("/{id}/deliver")
    @RolesAllowed({ Roles.ORG_ADMIN, Roles.MAIL_CLERK })
    public Response deliver(@PathParam("id") UUID id) {

        parcels.markDelivered(id);

        return Response.ok(
            Map.of("status", "DELIVERED")
        ).build();
    }

    // --------------------------------------------------
    // MARK PICKED UP
    // --------------------------------------------------
    @POST
    @Path("/{id}/pickup")
    @Consumes(MediaType.APPLICATION_JSON)
    @RolesAllowed({ Roles.ORG_ADMIN, Roles.MAIL_CLERK, Roles.MANAGER })
    public Response pickup(@PathParam("id") UUID id, Map<String, Object> body) {
        String pickedUpBy = body == null ? null : (String) body.get("pickedUpBy");
        parcels.markPickedUp(id, pickedUpBy);
        return Response.ok(Map.of("status", "PICKED_UP")).build();
    }

    // --------------------------------------------------
    // EVENTS
    // --------------------------------------------------
    @GET
    @Path("/{id}/events")
    @RolesAllowed({ Roles.ORG_ADMIN, Roles.MAIL_CLERK, Roles.MANAGER, Roles.AUDITOR })
    public Response events(@PathParam("id") UUID id) {
        List<ParcelEvent> events = parcels.listEvents(id);
        List<Map<String, Object>> items = events.stream().map(e -> Map.of(
            "id", e.getId().toString(),
            "parcelId", e.getParcelId().toString(),
            "type", e.getEventType(),
            "occurredAt", e.getOccurredAt().toString(),
            "actorEmail", e.getActorEmail() == null ? "" : e.getActorEmail(),
            // Force value type to Object so Map.of(...) doesn't infer Map<String, String>
            // when eventData is a String (or other non-String in the future).
            "data", (Object) e.getEventData()
        )).toList();
        return Response.ok(Map.of("count", items.size(), "items", items)).build();
    }
}
