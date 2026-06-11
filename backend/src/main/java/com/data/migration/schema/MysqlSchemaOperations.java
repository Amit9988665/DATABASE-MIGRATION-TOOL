package com.data.migration.schema;

import com.data.migration.config.JdbcTemplateFactory;
import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.DestinationColumnInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MysqlSchemaOperations
        implements SchemaOperations {

    private final JdbcTemplateFactory jdbcTemplateFactory;

    @Override
    public DatabaseType getDbType() {
        return DatabaseType.MYSQL;
    }

    @Override
    public JdbcTemplate createJdbcTemplate(
            DatabaseConnectionDTO connection) {

        return jdbcTemplateFactory.create(
                connection,
                DatabaseType.MYSQL.name()
        );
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

        Integer count =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM information_schema.schemata
                        WHERE schema_name = ?
                        """,
                        Integer.class,
                        databaseName
                );

        return count != null && count > 0;
    }

    @Override
    public boolean schemaExists(
            JdbcTemplate jdbc,
            String schemaName) {

        return databaseExists(jdbc, schemaName);
    }

    @Override
    public boolean tableExists(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName,
            String tableName) {

        Integer count =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM information_schema.tables
                        WHERE table_schema = ?
                        AND table_name = ?
                        """,
                        Integer.class,
                        databaseName,
                        tableName
                );

        return count != null && count > 0;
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

        return listDatabases(jdbc);
    }

    @Override
    public List<String> listTables(
            JdbcTemplate jdbc,
            String databaseName,
            String schemaName) {

        return jdbc.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = ?
                ORDER BY table_name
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

        return jdbc.query(
                """
                SELECT
                    column_name,
                    data_type,
                    is_nullable,
                    column_default
                FROM information_schema.columns
                WHERE table_schema = ?
                AND table_name = ?
                ORDER BY ordinal_position
                """,
                (rs, rowNum) ->
                        DestinationColumnInfo.builder()
                                .columnName(rs.getString("column_name"))
                                .dataType(rs.getString("data_type"))
                                .defaultExpression(rs.getString("column_default"))
                                .nullable("YES".equalsIgnoreCase(
                                        rs.getString("is_nullable")))
                                .build(),
                databaseName,
                tableName
        );
    }

    @Override
    public boolean testConnection(
            DatabaseConnectionDTO connection) {

        try {
            createJdbcTemplate(connection)
                    .queryForObject("SELECT 1", Integer.class);
            return true;
        } catch (Exception ex) {
            return false;
        }
    }
}
