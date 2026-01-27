package com.maildock.api;

import jakarta.json.Json;
import jakarta.json.JsonObject;
import jakarta.json.JsonReader;
import org.junit.jupiter.api.Test;

import java.io.StringReader;

import static org.junit.jupiter.api.Assertions.*;

class HealthReadyResourceTest {

    @Test
    void healthEndpointReturnsExpectedJson() {
        String json = new HealthResource().get();
        JsonObject obj = parse(json);

        assertEquals("OK", obj.getString("status"));
        assertEquals("maildock", obj.getString("service"));
        assertTrue(obj.containsKey("timestamp"));
    }

    @Test
    void readyEndpointReturnsExpectedJson() {
        String json = new ReadyResource().get();
        JsonObject obj = parse(json);

        assertEquals("READY", obj.getString("status"));
        assertEquals("maildock", obj.getString("service"));
        assertTrue(obj.containsKey("timestamp"));
    }

    private static JsonObject parse(String json) {
        try (JsonReader r = Json.createReader(new StringReader(json))) {
            return r.readObject();
        }
    }
}
