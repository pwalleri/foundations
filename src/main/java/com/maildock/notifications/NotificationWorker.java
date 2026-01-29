package com.maildock.notifications;

import com.maildock.config.Env;
import jakarta.ejb.Schedule;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;

/**
 * Background worker that processes the notification outbox.
 *
 * Disabled by default in test environments via MAILDOCK_NOTIF_WORKER_ENABLED.
 */
@Startup
@Singleton
public class NotificationWorker {

    private static final String DEMO_TENANT_ID = "00000000-0000-0000-0000-000000000001";

    @Inject
    private NotificationService notifications;

    /**
     * EJB timers don't run through the HTTP tenant filters, so we optionally run the
     * worker under a configured tenant schema.
     *
     * Expected env vars:
     * - MAILDOCK_DEFAULT_TENANT_ID (preferred)
     * - MAILDOCK_TENANT_ID (fallback)
     */
    private static String resolveTenantSchema() {
        String tenantId = Env.get("MAILDOCK_DEFAULT_TENANT_ID", "");
        if (tenantId == null || tenantId.isBlank()) {
            tenantId = Env.get("MAILDOCK_TENANT_ID", "");
        }
        if (tenantId == null || tenantId.isBlank()) {
            // Local/dev safe default so the worker doesn't spam logs on a fresh DB.
            tenantId = DEMO_TENANT_ID;
        }
        // Convert tenant UUID to schema name used by Flyway/TenantSchema.
        return "t_" + tenantId.replace("-", "").toLowerCase();
    }

    @Schedule(minute = "*", hour = "*", persistent = false)
    public void tick() {
        if (!Env.getBool("MAILDOCK_NOTIF_WORKER_ENABLED", true)) {
            return;
        }

        try {
            String schema = resolveTenantSchema();
            if (schema != null) {
                notifications.processDueInSchema(schema, 50);
            } else {
                // No default tenant configured; skip quietly in background.
                // (Without a tenant schema, we'd query the public schema and spam logs.)
                return;
            }
        } catch (Exception e) {
            // Never crash the container on a scheduled task.
            System.err.println("[MailDock][NotificationWorker] " + e.getMessage());
        }
    }
}
