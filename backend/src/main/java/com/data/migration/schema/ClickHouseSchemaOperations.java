package com.data.migration.schema;

import com.data.migration.config.ClickHouseJdbcFactory;
import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.DestinationColumnInfo;
import com.data.migration.repository.ClickHouseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ClickHouseSchemaOperations
        implements SchemaOperations {

    private final ClickHouseJdbcFactory clickHouseJdbcFactory;
    private final ClickHouseRepository clickHouseRepository;

    @Override
    public DatabaseType getDbType() {
        return DatabaseType.CLICKHOUSE;
    }

    @Override
    public JdbcTemplate createJdbcTemplate(
            DatabaseConnectionDTO connection) {

        return clickHouseJdbcFactory.create(connection);
    }

    @Override
    public JdbcTemplate createAdminJdbcTemplate(
            DatabaseConnectionDTO connection) {

        return createJdbcTemplate(connection);
    }

    @Override
    public void executeDdl(
            JdbcTemplate jdbc,
            String ddl) {

        jdbc.execute(ddl);
    }

    @Override
    public boolean databaseExists(
            JdbcTemplate jdbc,
            String databaseName) {

        return clickHouseRepository.databaseExists(
                jdbc,
                databaseName
        );
    }

    @Override
    public boolean schemaExists(
            JdbcTemplate jdbc,
            String schemaName) {

        return false;
    }

    @Override
    public boolean tableExists(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName,
            String tableName) {

        return clickHouseRepository.tableExists(
                jdbc,
                databaseName,
                tableName
        );
    }

    @Override
    public List<String> listDatabases(
            JdbcTemplate jdbc) {

        return jdbc.queryForList(
                "SHOW DATABASES",
                String.class
        );
    }

    @Override
    public List<String> listSchemas(
            JdbcTemplate jdbc) {

        return List.of();
    }

    @Override
    public List<String> listTables(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName) {

        return jdbc.queryForList(
                """
                SELECT name
                FROM system.tables
                WHERE database = ?
                ORDER BY name
                """,
                String.class,
                databaseName
        );
    }

    @Override
    public List<DestinationColumnInfo> listColumns(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName,
            String tableName) {

        return clickHouseRepository.getColumns(
                jdbc,
                databaseName,
                tableName
        );
    }

    @Override
    public boolean testConnection(
            DatabaseConnectionDTO connection) {

        return clickHouseRepository.testConnection(
                createJdbcTemplate(connection)
        );
    }
}
