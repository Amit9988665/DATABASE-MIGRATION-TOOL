package com.data.migration.util;

import com.data.migration.model.DatabaseConnectionDTO;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public final class JdbcUtil {

    private JdbcUtil() {
    }

    public static Connection getPostgresConnection(
            DatabaseConnectionDTO db)
            throws SQLException {

        String url = String.format(
                "jdbc:postgresql://%s:%d/%s",
                db.getHost(),
                db.getPort(),
                db.getDatabase()
        );

        return DriverManager.getConnection(
                url,
                db.getUsername(),
                db.getPassword()
        );
    }

    public static Connection getClickHouseConnection(
            DatabaseConnectionDTO db)
            throws SQLException {

        String url = String.format(
                "jdbc:clickhouse://%s:%d/%s",
                db.getHost(),
                db.getPort(),
                db.getDatabase()
        );

        return DriverManager.getConnection(
                url,
                db.getUsername(),
                db.getPassword()
        );
    }

    public static void close(
            AutoCloseable resource) {

        try {

            if (resource != null) {
                resource.close();
            }

        } catch (Exception ignored) {
        }
    }
}