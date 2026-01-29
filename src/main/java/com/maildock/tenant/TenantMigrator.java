package com.maildock.tenant;

import com.maildock.config.Env;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.flywaydb.core.Flyway;

import javax.sql.DataSource;
import java.util.UUID;

/**
 * On-demand tenant schema migration helper.
 *
 * Normal path is FlywayStartup (runs at deployment). This helper exists to make
 * the demo/dev experience resilient if the app is deployed before the DB/JNDI
 * is fully ready, or if a new tenant is introduced at runtime.
 */
@ApplicationScoped
public class TenantMigrator {

    @Inject
    DataSource ds;

    /**
     * If true, repositories may attempt a one-time migrate+retry when they hit
     * "relation does not exist" type errors.
     */
    public boolean autoMigrateEnabled() {
        return Env.getBool("MAILDOCK_AUTO_MIGRATE_ON_DEMAND", true);
    }

    public void migrate(UUID tenantId) {
        if (tenantId == null) throw new IllegalArgumentException("tenantId is required");

        String schema = TenantSchema.schemaFor(tenantId);

        Flyway.configure()
                .dataSource(ds)
                .schemas(schema)
                .defaultSchema(schema)
                .createSchemas(true)
                .locations("classpath:db/migration")
                .load()
                .migrate();
    }
}
