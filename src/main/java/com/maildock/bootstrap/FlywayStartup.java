package com.maildock.bootstrap;

import com.maildock.config.Env;
import com.maildock.health.ReadinessService;
import com.maildock.tenant.TenantSchema;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.inject.Inject;
import org.flywaydb.core.Flyway;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.UUID;

@Startup
@Singleton
public class FlywayStartup {

    private static final UUID DEMO_TENANT = UUID.fromString("00000000-0000-0000-0000-000000000001");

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

    private void migrateTenant(UUID tenantId) {
        String schema = TenantSchema.schemaFor(tenantId);

        try (Connection c = ds.getConnection()) {
            try (PreparedStatement ps = c.prepareStatement("CREATE SCHEMA IF NOT EXISTS " + schema)) {
                ps.execute();
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed creating tenant schema: " + schema, e);
        }

        Flyway.configure()
                .dataSource(ds)
                .schemas(schema)
                .defaultSchema(schema)
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }
}
