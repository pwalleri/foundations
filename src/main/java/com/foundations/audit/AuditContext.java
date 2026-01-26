package com.foundations.audit;

import java.util.UUID;

public final class AuditContext {

    private static final ThreadLocal<UUID> CORRELATION = new ThreadLocal<>();

    public static UUID correlationId() {
        UUID id = CORRELATION.get();
        if (id == null) {
            id = UUID.randomUUID();
            CORRELATION.set(id);
        }
        return id;
    }

    public static void clear() {
        CORRELATION.remove();
    }

    private AuditContext() {}
}
