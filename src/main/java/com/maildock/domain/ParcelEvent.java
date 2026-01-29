package com.maildock.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "parcel_events")
public class ParcelEvent {

    @Id
    @Column(name = "id", columnDefinition = "uuid")
    private UUID id;

    @Column(name = "parcel_id", nullable = false, columnDefinition = "uuid")
    private UUID parcelId;

    @Column(name = "event_type", nullable = false)
    private String eventType;

    @Column(name = "event_data")
    private String eventData;

    @Column(name = "actor_email")
    private String actorEmail;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    protected ParcelEvent() {
        // JPA
    }

    public ParcelEvent(UUID parcelId, String eventType, String actorEmail, String eventData) {
        this.id = UUID.randomUUID();
        this.parcelId = parcelId;
        this.eventType = eventType;
        this.actorEmail = actorEmail;
        this.eventData = eventData;
        this.occurredAt = OffsetDateTime.now();
    }

    public UUID getId() { return id; }
    public UUID getParcelId() { return parcelId; }
    public String getEventType() { return eventType; }
    public String getEventData() { return eventData; }
    public String getActorEmail() { return actorEmail; }
    public OffsetDateTime getOccurredAt() { return occurredAt; }
}
