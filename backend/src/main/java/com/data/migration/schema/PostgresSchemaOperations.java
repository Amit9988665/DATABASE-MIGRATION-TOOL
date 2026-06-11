package com.data.migration.schema;

import com.data.migration.config.PostgresJdbcFactory;
import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.DestinationColumnInfo;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class PostgresSchemaOperations
        implements SchemaOperations {

    private final PostgresJdbcFactory postgresJdbcFactory;

    @Override
    public DatabaseType getDbType() {
        return DatabaseType.POSTGRESQL;
    }

    @Override
    public JdbcTemplate createJdbcTemplate(
            DatabaseConnectionDTO connection) {

        return postgresJdbcFactory.create(connection);
    }

    @Override
    public JdbcTemplate createAdminJdbcTemplate(
            DatabaseConnectionDTO connection) {

        DatabaseConnectionDTO admin = copyConnection(connection);
        admin.setDatabase("postgres");
        return postgresJdbcFactory.create(admin);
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
                        FROM pg_database
                        WHERE datname = ?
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

        Integer count =
                jdbc.queryForObject(
                        """
                        SELECT COUNT(*)
                        FROM information_schema.schemata
                        WHERE schema_name = ?
                        """,
                        Integer.class,
                        schemaName
                );

        return count != null && count > 0;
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
                        AND table_type = 'BASE TABLE'
                        """,
                        Integer.class,
                        resolveSchema(schemaName),
                        tableName
                );

        return count != null && count > 0;
    }

    @Override
    public List<String> listDatabases(
            JdbcTemplate jdbc) {

        return jdbc.queryForList(
                """
                SELECT datname
                FROM pg_database
                WHERE datistemplate = false
                ORDER BY datname
                """,
                String.class
        );
    }

    @Override
    public List<String> listSchemas(
            JdbcTemplate jdbc) {

        return jdbc.queryForList(
                """
                SELECT schema_name
                FROM information_schema.schemata
                ORDER BY schema_name
                """,
                String.class
        );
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
                AND table_type = 'BASE TABLE'
                ORDER BY table_name
                """,
                String.class,
                resolveSchema(schemaName)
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
                resolveSchema(schemaName),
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

    private DatabaseConnectionDTO copyConnection(
            DatabaseConnectionDTO source) {

        DatabaseConnectionDTO copy = new DatabaseConnectionDTO();
        copy.setHost(source.getHost());
        copy.setPort(source.getPort());
        copy.setDatabase(source.getDatabase());
        copy.setUsername(source.getUsername());
        copy.setPassword(source.getPassword());
        copy.setSslEnabled(source.getSslEnabled());
        return copy;
    }

    private String resolveSchema(String schemaName) {
        return schemaName == null || schemaName.isBlank()
                ? "public"
                : schemaName;
    }
}
