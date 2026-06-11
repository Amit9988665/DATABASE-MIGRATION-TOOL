package com.data.migration.repository;

import com.data.migration.model.DestinationColumnInfo;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;
import java.util.Map;
import java.util.Set;

public interface ClickHouseRepository {

    void createDatabase(
            JdbcTemplate jdbc,
            String databaseName
    );

    void createTable(
            JdbcTemplate jdbc,
            String ddl
    );

    void addColumn(
            JdbcTemplate jdbc,
            String ddl
    );

    void insertBatch(
            JdbcTemplate jdbc,
            String insertSql,
            List<Map<String,Object>> rows
    );

    boolean tableExists(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName
    );

    boolean databaseExists(
            JdbcTemplate jdbc,
            String databaseName
    );

    List<DestinationColumnInfo> getColumns(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName
    );

    boolean testConnection(
            JdbcTemplate jdbc
    );

    long getTableCount(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName
    );

    Set<String> getExistingPrimaryKeyValues(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName,
            List<String> primaryKeys
    );
}