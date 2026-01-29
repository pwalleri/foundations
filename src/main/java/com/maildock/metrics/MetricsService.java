package com.maildock.metrics;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@ApplicationScoped
public class MetricsService {

    private final ConcurrentHashMap<String, AtomicLong> counters =
            new ConcurrentHashMap<>();

    /** Increment by 1 */
    public void inc(String key) {
        counters
                .computeIfAbsent(key, k -> new AtomicLong(0))
                .incrementAndGet();
    }

    /** Get current value (0 if absent) */
    public long get(String key) {
        AtomicLong v = counters.get(key);
        return v != null ? v.get() : 0L;
    }

    /** Immutable snapshot for APIs / tests */
    public Map<String, Long> snapshot() {
        Map<String, Long> snap = new java.util.HashMap<>();
        counters.forEach((k, v) -> snap.put(k, v.get()));
        return Map.copyOf(snap); // HARD immutable (test expects exception)
    }
}
