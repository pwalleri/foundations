
package com.foundations.bootstrap;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import jakarta.ejb.Singleton;
import jakarta.ejb.Startup;
import javax.sql.DataSource;

import org.flywaydb.core.Flyway;

@Startup
@Singleton
public class FlywayStartup {

    @Resource(lookup = "jdbc/foundationsDS")
    private DataSource dataSource;

    @PostConstruct
    public void migrate() {
        Flyway.configure()
              .dataSource(dataSource)
              .schemas("foundations_control")
              .locations("classpath:db/migration")
              .baselineOnMigrate(true)
              .load()
              .migrate();
    }
}
