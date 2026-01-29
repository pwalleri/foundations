package com.maildock.bootstrap;

import com.maildock.config.Env;
import com.maildock.health.ReadinessService;
import com.maildock.tenant.TenantSchema;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;
import jakarta.inject.Inject;
import org.flywaydb.core.Flyway;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.UUID;

@Startup
@Singleton
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class FlywayStartup {

    private static final UUID DEMO_TENANT =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    /**
     * JNDI for the JDBC pool in Payara/GlassFish.
     * Default stays as-is, but you can override by creating an alias in Payara if needed.
     */
    @Resource(lookup = "jdbc/MailDockDS")
    private DataSource ds;

    @Inject
    private ReadinessService readiness;

    @PostConstruct
    public void init() {
        readiness.markNotReady();

        if (!Env.getBool("MAILDOCK_FLYWAY_ENABLED", true)) {
            readiness.markReady();
            return;
        }

        int retries = Env.getInt("MAILDOCK_FLYWAY_RETRIES", 10);
        int retryMs = Env.getInt("MAILDOCK_FLYWAY_RETRY_MS", 1500);

        RuntimeException last = null;

        for (int i = 1; i <= retries; i++) {
            try {
                // Quick sanity check so failures are clear (db down, bad creds, pool misconfig, etc.)
                verifyConnection();

                migrateTenant(DEMO_TENANT);
                readiness.markReady();
                return;
            } catch (RuntimeException e) {
                last = e;
                try { Thread.sleep(retryMs); } catch (InterruptedException ignored) {}
            }
        }

        throw last != null ? last : new RuntimeException("Flyway init failed.");
    }

    private void verifyConnection() {
        try (Connection c = ds.getConnection()) {
            if (c == null) throw new IllegalStateException("DataSource returned null Connection");
            if (c.isClosed()) throw new IllegalStateException("DataSource returned CLOSED Connection");
            // Touch metadata to force a real round-trip.
            c.getMetaData().getDatabaseProductName();
        } catch (SQLException e) {
            throw new IllegalStateException("Database connection check failed (is DB up? pool creds/url correct?)", e);
        }
    }

    private void migrateTenant(UUID tenantId) {
        String schema = TenantSchema.schemaFor(tenantId);

        Flyway flyway = Flyway.configure()
                .dataSource(ds)
                .schemas(schema)
                .defaultSchema(schema)
                .createSchemas(true)
                .locations("classpath:db/migration")
                .load();

        flyway.migrate();
    }
}
