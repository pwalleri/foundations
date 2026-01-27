package com.maildock.db;

import jakarta.annotation.Resource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

import javax.sql.DataSource;

@ApplicationScoped
public class DataSourceProducer {
    @Resource(lookup = "jdbc/MailDockDS")
    private DataSource ds;

    @Produces
    public DataSource dataSource() {
        return ds;
    }
}
