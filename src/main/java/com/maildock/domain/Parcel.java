package com.maildock.domain;

import jakarta.persistence.*;

// IMPORTANT:
// Do NOT use an EclipseLink @Converter/@Convert for UUIDs with PostgreSQL.
// EclipseLink + PostgreSQL can bind java.util.UUID natively when the column is UUID.
// Using a converter causes EclipseLink to bind UUID values as VARCHAR, which breaks inserts.
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "parcels")
public class Parcel {

    @Id
    @Column(name = "id", columnDefinition = "uuid")
    private UUID id;

    @Column(name = "tracking_number")
    private String trackingNumber;

    @Column(nullable = false)
    private String carrier;

    @Column(nullable = false)
    private String recipient;

    @Column(nullable = false)
    private String status;

    @Column(name = "received_at", nullable = false)
    private OffsetDateTime receivedAt;

    @Column(name = "delivered_at")
    private OffsetDateTime deliveredAt;

    @Column(name = "picked_up_at")
    private OffsetDateTime pickedUpAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    protected Parcel() {
        // JPA
    }

    public Parcel(String carrier, String recipient, String trackingNumber) {
        this.carrier = carrier;
        this.recipient = recipient;
        this.trackingNumber = trackingNumber;
        this.status = "RECEIVED";
        this.receivedAt = OffsetDateTime.now();
        this.createdAt = OffsetDateTime.now();
    }

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (createdAt == null) createdAt = OffsetDateTime.now();
        if (receivedAt == null) receivedAt = OffsetDateTime.now();
        if (status == null) status = "RECEIVED";
    }

    // ─── getters / setters ───

    public UUID getId() { return id; }

    public String getTrackingNumber() { return trackingNumber; }

    public String getCarrier() { return carrier; }

    public String getRecipient() { return recipient; }

    public String getStatus() { return status; }

    public OffsetDateTime getReceivedAt() { return receivedAt; }

    public OffsetDateTime getDeliveredAt() { return deliveredAt; }

    public OffsetDateTime getPickedUpAt() { return pickedUpAt; }

    public void markDelivered() {
        // Allowed transition: RECEIVED -> DELIVERED
        // Idempotent: DELIVERED -> DELIVERED
        // Disallowed: PICKED_UP -> DELIVERED
        if ("PICKED_UP".equals(this.status)) {
            throw new IllegalStateException("Cannot deliver a picked-up parcel");
        }
        if ("DELIVERED".equals(this.status)) {
            return; // idempotent
        }
        if (!"RECEIVED".equals(this.status)) {
            throw new IllegalStateException("Cannot deliver parcel in state: " + this.status);
        }
        this.status = "DELIVERED";
        this.deliveredAt = OffsetDateTime.now();
    }

    public void markPickedUp() {
        // Allowed transition: DELIVERED -> PICKED_UP
        // Idempotent: PICKED_UP -> PICKED_UP
        // Disallowed: RECEIVED -> PICKED_UP
        if ("PICKED_UP".equals(this.status)) {
            return; // idempotent
        }
        if (!"DELIVERED".equals(this.status)) {
            throw new IllegalStateException("Cannot pick up parcel in state: " + this.status);
        }
        this.status = "PICKED_UP";
        this.pickedUpAt = OffsetDateTime.now();
    }
}
