package com.foundations.audit;

import java.util.UUID;

/**
 * Thread-local audit context.
 *
 * - Correlation ID is always present (generated if missing).
 * - Actor/org are optional (set by auth filter when a JWT is present).
 */
public final class AuditContext {

    private static final ThreadLocal<UUID> CORRELATION = new ThreadLocal<>();
    private static final ThreadLocal<UUID> ACTOR_USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<UUID> ORG_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> SUBJECT = new ThreadLocal<>();

    private AuditContext() {}

    /** Ensure a correlation id exists for the current thread, and return it. */
    public static UUID correlationId() {
        UUID id = CORRELATION.get();
        if (id == null) {
            id = UUID.randomUUID();
            CORRELATION.set(id);
        }
        return id;
    }

    /** Explicitly set correlation id (e.g., from inbound header). */
    public static void setCorrelationId(UUID id) {
        if (id == null) return;
        CORRELATION.set(id);
    }

    /** Set the authenticated actor for this request (optional). */
    public static void setOrgId(UUID orgId) {
        if (orgId != null) ORG_ID.set(orgId);
    }

    public static void setActor(UUID userId, UUID orgId, String subject) {
        if (userId != null) ACTOR_USER_ID.set(userId);
        if (orgId != null) ORG_ID.set(orgId);
        if (subject != null) SUBJECT.set(subject);
    }

    public static UUID actorUserId() { return ACTOR_USER_ID.get(); }

    public static UUID orgId() { return ORG_ID.get(); }

    /** Typically email/username from Principal.getName(). */
    public static String subject() { return SUBJECT.get(); }

    /** Clear all thread-locals (always call at end of request). */
    public static void clear() {
        CORRELATION.remove();
        ACTOR_USER_ID.remove();
        ORG_ID.remove();
        SUBJECT.remove();
    }
}
