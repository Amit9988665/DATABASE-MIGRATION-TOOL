package com.data.migration.schema;

import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.DestinationColumnInfo;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

public interface SchemaOperations {

    DatabaseType getDbType();

    JdbcTemplate createJdbcTemplate(
            DatabaseConnectionDTO connection
    );

    JdbcTemplate createAdminJdbcTemplate(
            DatabaseConnectionDTO connection
    );

    void executeDdl(
            JdbcTemplate jdbc,
            String ddl
    );

    boolean databaseExists(
            JdbcTemplate jdbc,
            String databaseName
    );

    boolean schemaExists(
            JdbcTemplate jdbc,
            String schemaName
    );

    boolean tableExists(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName,
            String tableName
    );

    List<String> listDatabases(
            JdbcTemplate jdbc
    );

    List<String> listSchemas(
            JdbcTemplate jdbc
    );

    List<String> listTables(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName
    );

    List<DestinationColumnInfo> listColumns(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName,
            String tableName
    );

    boolean testConnection(
            DatabaseConnectionDTO connection
    );
}
