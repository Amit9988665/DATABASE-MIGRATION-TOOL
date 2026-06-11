package com.data.migration.config;

import com.data.migration.model.DatabaseConnectionDTO;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.stereotype.Component;

@Component
public class JdbcTemplateFactory {

    public JdbcTemplate create(
            DatabaseConnectionDTO db,
            String dbType) {

        DriverManagerDataSource ds =
                new DriverManagerDataSource();

        switch (dbType.toUpperCase()) {

            case "POSTGRESQL":

                ds.setDriverClassName(
                        "org.postgresql.Driver"
                );

                ds.setUrl(
                        String.format(
                                "jdbc:postgresql://%s:%d/%s",
                                db.getHost(),
                                db.getPort(),
                                db.getDatabase()
                        )
                );
                break;

            case "MYSQL":

                ds.setDriverClassName(
                        "com.mysql.cj.jdbc.Driver"
                );

                ds.setUrl(
                        String.format(
                                "jdbc:mysql://%s:%d/%s"
                                        + "?useSSL=false"
                                        + "&allowPublicKeyRetrieval=true"
                                        + "&zeroDateTimeBehavior=CONVERT_TO_NULL",
                                db.getHost(),
                                db.getPort(),
                                db.getDatabase()
                        )
                );
                break;

            case "CLICKHOUSE":

                ds.setDriverClassName(
                        "com.clickhouse.jdbc.ClickHouseDriver"
                );

                ds.setUrl(
                        String.format(
                                "jdbc:clickhouse://%s:%d/%s",
                                db.getHost(),
                                db.getPort(),
                                db.getDatabase()
                        )
                );
                break;

            default:
                throw new RuntimeException(
                        "Unsupported DB Type : "
                                + dbType
                );
        }

        ds.setUsername(db.getUsername());
        ds.setPassword(db.getPassword());

        return new JdbcTemplate(ds);
    }
}