package com.maildock.metrics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class MetricsServiceTest {

    @Test
    void incrementsAndReadsCounters() {
        MetricsService metrics = new MetricsService();

        assertEquals(0L, metrics.get("test.counter"));

        metrics.inc("test.counter");
        metrics.inc("test.counter");
        metrics.inc("test.counter");

        assertEquals(3L, metrics.get("test.counter"));
    }

    @Test
    void snapshotIsImmutableAndAccurate() {
        MetricsService metrics = new MetricsService();

        metrics.inc("a");
        metrics.inc("b");
        metrics.inc("b");

        var snap = metrics.snapshot();

        assertEquals(1L, snap.get("a"));
        assertEquals(2L, snap.get("b"));

        assertThrows(UnsupportedOperationException.class,
                () -> snap.put("c", 3L));
    }
}
