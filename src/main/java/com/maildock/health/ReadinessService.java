package com.maildock.health;

import jakarta.enterprise.context.ApplicationScoped;
import java.util.concurrent.atomic.AtomicBoolean;

@ApplicationScoped
public class ReadinessService {
    private final AtomicBoolean ready = new AtomicBoolean(false);
    public boolean isReady() { return ready.get(); }
    public void markReady() { ready.set(true); }
    public void markNotReady() { ready.set(false); }
}
