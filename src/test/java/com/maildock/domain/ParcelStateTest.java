package com.maildock.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class ParcelStateTest {

    @Test
    void receivedCanBeDelivered_thenPickedUp() {
        Parcel p = new Parcel("UPS", "Alice", "1Z");
        assertEquals("RECEIVED", p.getStatus());

        p.markDelivered();
        assertEquals("DELIVERED", p.getStatus());
        assertNotNull(p.getDeliveredAt());

        p.markPickedUp();
        assertEquals("PICKED_UP", p.getStatus());
        assertNotNull(p.getPickedUpAt());
    }

    @Test
    void cannotPickUpUnlessDelivered() {
        Parcel p = new Parcel("FedEx", "Bob", null);
        IllegalStateException ex = assertThrows(IllegalStateException.class, p::markPickedUp);
        assertTrue(ex.getMessage().contains("Cannot pick up"));
        assertEquals("RECEIVED", p.getStatus());
    }

    @Test
    void cannotDeliverAfterPickedUp() {
        Parcel p = new Parcel("Purolator", "Carol", null);
        p.markDelivered();
        p.markPickedUp();

        IllegalStateException ex = assertThrows(IllegalStateException.class, p::markDelivered);
        assertTrue(ex.getMessage().contains("Cannot deliver"));
        assertEquals("PICKED_UP", p.getStatus());
    }

    @Test
    void transitionsAreIdempotent() {
        Parcel p = new Parcel("DHL", "Dave", "X");
        p.markDelivered();
        var deliveredAt = p.getDeliveredAt();

        // deliver again: no exception, no state change
        assertDoesNotThrow(p::markDelivered);
        assertEquals("DELIVERED", p.getStatus());
        assertEquals(deliveredAt, p.getDeliveredAt());

        p.markPickedUp();
        var pickedUpAt = p.getPickedUpAt();

        // pickup again: no exception, no state change
        assertDoesNotThrow(p::markPickedUp);
        assertEquals("PICKED_UP", p.getStatus());
        assertEquals(pickedUpAt, p.getPickedUpAt());
    }
}
