package com.maildock.service;

import com.maildock.audit.AuditContext;
import com.maildock.audit.AuditService;
import com.maildock.domain.Parcel;
import com.maildock.domain.ParcelEvent;
import com.maildock.metrics.MetricsService;
import com.maildock.notifications.NotificationService;
import jakarta.json.Json;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.transaction.Transactional;

import java.util.List;
import java.util.UUID;

@ApplicationScoped
public class ParcelService {

    @PersistenceContext
    private EntityManager em;

    @Inject
    private AuditContext audit;

    @Inject
    private AuditService auditService;

    @Inject
    private MetricsService metrics;

    @Inject
    private NotificationService notifications;

    @Transactional
    public Parcel createParcel(String carrier,
                               String recipient,
                               String trackingNumber) {

        Parcel parcel = new Parcel(carrier, recipient, trackingNumber);
        em.persist(parcel);

        String data = Json.createObjectBuilder()
                .add("carrier", carrier)
                .add("recipient", recipient)
                .add("trackingNumber", trackingNumber == null ? "" : trackingNumber)
                .build()
                .toString();

        recordEvent(parcel.getId(), "PARCEL_RECEIVED", data);

        if (auditService != null) {
            auditService.log(new AuditService.AuditEvent(
                    java.util.UUID.randomUUID(),
                    null,
                    audit.getCorrelationId(),
                    audit.getActorEmail(),
                    audit.getActorRoles(),
                    "PARCEL_RECEIVED",
                    null,
                    null,
                    null,
                    null,
                    null,
                    Json.createObjectBuilder()
                            .add("parcelId", parcel.getId().toString())
                            .add("carrier", carrier)
                            .add("recipient", recipient)
                            .add("trackingNumber", trackingNumber == null ? "" : trackingNumber)
                            .build()
                            .toString()
            ));
        }

        if (metrics != null) {
            metrics.inc("parcels_created_total");
        }
        if (notifications != null) {
            notifications.enqueueParcelReceived(parcel);
        }

        return parcel;
    }

    public Parcel findParcel(UUID id) {
        return em.find(Parcel.class, id);
    }

    public List<Parcel> listParcels() {
        return em.createQuery(
            "SELECT p FROM Parcel p ORDER BY p.receivedAt DESC",
            Parcel.class
        ).getResultList();
    }

    @Transactional
    public void markDelivered(UUID parcelId) {
        Parcel parcel = em.find(Parcel.class, parcelId);
        if (parcel == null) {
            throw new IllegalArgumentException("Parcel not found");
        }

        String before = parcel.getStatus();
        parcel.markDelivered();

        // Only record side effects if the state actually changed.
        if (!before.equals(parcel.getStatus())) {
            recordEvent(parcelId, "PARCEL_DELIVERED", "{}");

            if (auditService != null) {
                auditService.log(new AuditService.AuditEvent(
                        java.util.UUID.randomUUID(),
                        null,
                        audit.getCorrelationId(),
                        audit.getActorEmail(),
                        audit.getActorRoles(),
                        "PARCEL_DELIVERED",
                        null,
                        null,
                        null,
                        null,
                        null,
                        Json.createObjectBuilder()
                                .add("parcelId", parcelId.toString())
                                .build()
                                .toString()
                ));
            }

            if (metrics != null) {
                metrics.inc("parcels_delivered_total");
            }

            if (notifications != null) {
                notifications.enqueueParcelDelivered(parcel);
            }
        }
    }

    @Transactional
    public void markPickedUp(UUID parcelId, String pickedUpBy) {
        Parcel parcel = em.find(Parcel.class, parcelId);
        if (parcel == null) {
            throw new IllegalArgumentException("Parcel not found");
        }

        String before = parcel.getStatus();
        parcel.markPickedUp();

        // Only record side effects if the state actually changed.
        if (!before.equals(parcel.getStatus())) {
            String safeName = pickedUpBy == null ? "" : pickedUpBy.trim();
            String data = safeName.isEmpty()
                    ? "{}"
                    : Json.createObjectBuilder()
                        .add("pickedUpBy", safeName)
                        .build()
                        .toString();

            recordEvent(parcelId, "PARCEL_PICKED_UP", data);

            if (auditService != null) {
                auditService.log(new AuditService.AuditEvent(
                        java.util.UUID.randomUUID(),
                        null,
                        audit.getCorrelationId(),
                        audit.getActorEmail(),
                        audit.getActorRoles(),
                        "PARCEL_PICKED_UP",
                        null,
                        null,
                        null,
                        null,
                        null,
                        Json.createObjectBuilder()
                                .add("parcelId", parcelId.toString())
                                .add("pickedUpBy", safeName)
                                .build()
                                .toString()
                ));
            }

            if (metrics != null) {
                metrics.inc("parcels_picked_up_total");
            }
        }
    }

    public List<ParcelEvent> listEvents(UUID parcelId) {
        return em.createQuery(
                "select e from ParcelEvent e where e.parcelId = :pid order by e.occurredAt asc",
                ParcelEvent.class)
                .setParameter("pid", parcelId)
                .getResultList();
    }

    private void recordEvent(UUID parcelId,
                             String type,
                             String data) {

        ParcelEvent evt = new ParcelEvent(
            parcelId,
            type,
            audit.getActorEmail(),
            data
        );
        em.persist(evt);
    }
}
