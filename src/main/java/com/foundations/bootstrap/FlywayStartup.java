package com.foundations.bootstrap;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import jakarta.ejb.TransactionAttribute;
import jakarta.ejb.TransactionAttributeType;

import java.sql.Connection;
import java.util.logging.Level;
import java.util.logging.Logger;

import javax.sql.DataSource;

import org.flywaydb.core.Flyway;

/**
 * Runs Flyway migrations at application startup.
 *
 * IMPORTANT:
 * - Must NOT run inside a container-managed transaction (JTA), or Payara may close/rollback
 *   the underlying pooled connection while Flyway is still probing metadata.
 */
@Startup
@Singleton
@TransactionAttribute(TransactionAttributeType.NOT_SUPPORTED)
public class FlywayStartup {

    private static final Logger LOG = Logger.getLogger(FlywayStartup.class.getName());

    @Resource(lookup = "jdbc/foundationsDS")
    private DataSource dataSource;

    @PostConstruct
    public void migrate() {
        // Small retry loop helps when Postgres is starting/restarting.
        final int maxAttempts = 10;
        final long sleepMs = 1500;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                // sanity-check the pool early so errors are clearer than Flyway stack traces
                try (Connection c = dataSource.getConnection()) {
                    // no-op: just validate that we can connect
                }

                Flyway.configure()
                        .dataSource(dataSource)
                        .defaultSchema("foundations_control")
                        .schemas("foundations_control", "foundations_audit")
                        .locations("classpath:db/migration")
                        .baselineOnMigrate(true)
                        .load()
                        .migrate();

                LOG.info("Flyway migrations complete.");
                return;
            } catch (Exception e) {
                LOG.log(Level.SEVERE, "Flyway migrate attempt " + attempt + "/" + maxAttempts + " failed.", e);
                if (attempt == maxAttempts) {
                    throw new IllegalStateException("Flyway startup migration failed after " + maxAttempts + " attempts.", e);
                }
                try {
                    Thread.sleep(sleepMs);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    throw new IllegalStateException("Flyway startup interrupted.", ie);
                }
            }
        }
    }
}
