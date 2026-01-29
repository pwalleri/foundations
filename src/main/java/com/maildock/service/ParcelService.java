package com.maildock.service;

import com.maildock.audit.AuditContext;
import com.maildock.domain.Parcel;
import com.maildock.domain.ParcelEvent;
import com.maildock.metrics.MetricsService;
import com.maildock.notifications.NotificationService;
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
    private MetricsService metrics;

    @Inject
    private NotificationService notifications;

    @Transactional
    public Parcel createParcel(String carrier,
                               String recipient,
                               String trackingNumber) {

        Parcel parcel = new Parcel(carrier, recipient, trackingNumber);
        em.persist(parcel);

        recordEvent(
            parcel.getId(),
            "PARCEL_RECEIVED",
            "{\"carrier\":\"" + carrier + "\"}"
        );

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

        parcel.markDelivered();

        recordEvent(
            parcelId,
            "PARCEL_DELIVERED",
            "{}"
        );

        if (metrics != null) {
            metrics.inc("parcels_delivered_total");
        }

        if (notifications != null) {
            notifications.enqueueParcelDelivered(parcel);
        }
    }

    @Transactional
    public void markPickedUp(UUID parcelId, String pickedUpBy) {
        Parcel parcel = em.find(Parcel.class, parcelId);
        if (parcel == null) {
            throw new IllegalArgumentException("Parcel not found");
        }

        parcel.markPickedUp();

        String safeName = pickedUpBy == null ? "" : pickedUpBy.trim();
        // Store as JSON text to keep the event table schema simple.
        String data = safeName.isEmpty()
                ? "{}"
                : ("{\"pickedUpBy\":\"" + safeName.replace("\"", "'") + "\"}");

        recordEvent(
            parcelId,
            "PARCEL_PICKED_UP",
            data
        );

        if (metrics != null) {
            metrics.inc("parcels_picked_up_total");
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
