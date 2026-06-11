package com.data.migration.config;

import com.data.migration.model.DatabaseConnectionDTO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;

@Component
public class PostgresJdbcFactory {

    public JdbcTemplate create(DatabaseConnectionDTO db) {

        String url = String.format(
                "jdbc:postgresql://%s:%d/%s",
                db.getHost(),
                db.getPort(),
                db.getDatabase()
        );

        DriverManagerDataSource ds =
                new DriverManagerDataSource();

        ds.setDriverClassName(
                "org.postgresql.Driver"
        );

        ds.setUrl(url);
        ds.setUsername(db.getUsername());
        ds.setPassword(db.getPassword());

        return new JdbcTemplate(ds);
    }
}