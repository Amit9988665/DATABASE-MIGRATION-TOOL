package com.data.migration.metadata;

import org.springframework.jdbc.core.JdbcTemplate;

public class MetadataContext {

    private static JdbcTemplate jdbc;

    private MetadataContext() {
    }

    public static void setJdbc(
            JdbcTemplate jdbcTemplate) {

        jdbc = jdbcTemplate;
    }

    public static JdbcTemplate getJdbc() {
        return jdbc;
    }
}