package com.data.migration.repositoryimpl;

import com.data.migration.model.DestinationColumnInfo;
import com.data.migration.repository.ClickHouseRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.BatchPreparedStatementSetter;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Repository
public class ClickHouseRepositoryImpl
        implements ClickHouseRepository {

    private boolean isPostgres(JdbcTemplate jdbc) {
        try {
            return jdbc.execute((Connection c) ->
                c.getMetaData().getDatabaseProductName().toUpperCase().contains("POSTGRESQL"));
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public void createDatabase(
            JdbcTemplate jdbc,
            String databaseName) {

        if (isPostgres(jdbc)) {
            jdbc.execute("CREATE DATABASE \"" + databaseName + "\"");
        } else {
            jdbc.execute(
                    "CREATE DATABASE IF NOT EXISTS " + databaseName
            );
        }
    }

    @Override
    public void createTable(
            JdbcTemplate jdbc,
            String ddl) {

        jdbc.execute(ddl);
    }

    @Override
    public void addColumn(
            JdbcTemplate jdbc,
            String ddl) {

        jdbc.execute(ddl);
    }

    @Override
    public boolean databaseExists(
            JdbcTemplate jdbc,
            String databaseName) {

        if (isPostgres(jdbc)) {
            Integer count = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM pg_database WHERE datname = ?",
                    Integer.class,
                    databaseName
            );
            return count != null && count > 0;
        } else {
            Integer count =
                    jdbc.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM system.databases
                            WHERE name = ?
                            """,
                            Integer.class,
                            databaseName
                    );

            return count != null && count > 0;
        }
    }

    @Override
    public List<DestinationColumnInfo> getColumns(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName) {

        if (isPostgres(jdbc)) {
            String schema = (databaseName == null || databaseName.isBlank()) ? "public" : databaseName;
            return jdbc.query(
                    """
                    SELECT
                        column_name AS name,
                        data_type AS type,
                        column_default AS default_expression,
                        is_nullable
                    FROM information_schema.columns
                    WHERE table_schema = ?
                    AND table_name = ?
                    ORDER BY ordinal_position
                    """,
                    (rs, rowNum) ->
                            DestinationColumnInfo.builder()
                                    .columnName(rs.getString("name"))
                                    .dataType(rs.getString("type"))
                                    .defaultExpression(rs.getString("default_expression"))
                                    .nullable("YES".equalsIgnoreCase(rs.getString("is_nullable")))
                                    .build(),
                    schema,
                    tableName
            );
        } else {
            return jdbc.query(
                    """
                    SELECT
                        name,
                        type,
                        default_expression
                    FROM system.columns
                    WHERE database = ?
                    AND table = ?
                    ORDER BY position
                    """,
                    (rs, rowNum) ->
                            DestinationColumnInfo.builder()
                                    .columnName(rs.getString("name"))
                                    .dataType(rs.getString("type"))
                                    .defaultExpression(rs.getString("default_expression"))
                                    .nullable(
                                            rs.getString("type") != null
                                                    && rs.getString("type")
                                                            .startsWith("Nullable")
                                    )
                                    .build(),
                    databaseName,
                    tableName
            );
        }
    }

    @Override
    public boolean tableExists(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName) {

        if (isPostgres(jdbc)) {
            String schema = (databaseName == null || databaseName.isBlank()) ? "public" : databaseName;
            Integer count = jdbc.queryForObject(
                    """
                    SELECT COUNT(*)
                    FROM information_schema.tables
                    WHERE table_schema = ?
                    AND table_name = ?
                    AND table_type = 'BASE TABLE'
                    """,
                    Integer.class,
                    schema,
                    tableName
            );
            return count != null && count > 0;
        } else {
            Integer count =
                    jdbc.queryForObject(
                            """
                            SELECT COUNT(*)
                            FROM system.tables
                            WHERE database = ?
                            AND name = ?
                            """,
                            Integer.class,
                            databaseName,
                            tableName
                    );

            return count != null && count > 0;
        }
    }

    @Override
    public boolean testConnection(
            JdbcTemplate jdbc) {

        try {

            jdbc.queryForObject(
                    "SELECT 1",
                    Integer.class
            );

            return true;

        } catch (Exception ex) {

            return false;
        }
    }

    @Override
    public void insertBatch(
            JdbcTemplate jdbc,
            String insertSql,
            List<Map<String, Object>> rows) {

        if (rows == null || rows.isEmpty()) {
            return;
        }

        List<String> columns =
                rows.get(0)
                        .keySet()
                        .stream()
                        .toList();

        boolean targetIsPostgres = isPostgres(jdbc);

        jdbc.batchUpdate(
                insertSql,
                new BatchPreparedStatementSetter() {

                    @Override
                    public void setValues(
                            PreparedStatement ps,
                            int i) throws SQLException {

                        Map<String, Object> row = rows.get(i);

                        for (int j = 0; j < columns.size(); j++) {

                            Object value = row.get(columns.get(j));

                            ps.setObject(
                                    j + 1,
                                    sanitizeValue(value, targetIsPostgres)
                            );
                        }
                    }

                    @Override
                    public int getBatchSize() {
                        return rows.size();
                    }
                }
        );
    }

    @Override
    public long getTableCount(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName) {

        String sql;
        if (isPostgres(jdbc)) {
            String schema = (databaseName == null || databaseName.isBlank()) ? "public" : databaseName;
            sql = "SELECT COUNT(*) FROM \"" + schema + "\".\"" + tableName + "\"";
        } else {
            sql = "SELECT COUNT(*) FROM " + databaseName + "." + tableName;
        }

        Long count = jdbc.queryForObject(sql, Long.class);
        return count != null ? count : 0L;
    }

    @Override
    public Set<String> getExistingPrimaryKeyValues(
            JdbcTemplate jdbc,
            String databaseName,
            String tableName,
            List<String> primaryKeys) {

        String sql;
        if (isPostgres(jdbc)) {
            String schema = (databaseName == null || databaseName.isBlank()) ? "public" : databaseName;
            String selectExpr;
            if (primaryKeys.size() == 1) {
                selectExpr = "COALESCE(\"" + primaryKeys.get(0) + "\"::text, '')";
            } else {
                selectExpr = "CONCAT(" + primaryKeys.stream()
                        .map(pk -> "COALESCE(\"" + pk + "\"::text, '')")
                        .collect(Collectors.joining(", '|', ")) + ")";
            }
            sql = "SELECT " + selectExpr + " FROM \"" + schema + "\".\"" + tableName + "\"";
        } else {
            String selectExpr = primaryKeys.size() == 1
                    ? "toString(" + primaryKeys.get(0) + ")"
                    : "concat(" + primaryKeys.stream()
                            .map(pk -> "toString(" + pk + ")")
                            .collect(Collectors.joining(", '|', ")) + ")";

            sql = "SELECT " + selectExpr
                    + " FROM " + databaseName + "." + tableName;
        }

        List<String> values = jdbc.queryForList(sql, String.class);
        return new HashSet<>(values);
    }

    /**
     * Converts PostgreSQL-specific types that the ClickHouse JDBC driver
     * cannot handle into plain Java strings:
     *
     *  - PGobject  (covers json, jsonb, hstore, xml, inet, cidr, macaddr, …)
     *  - java.sql.Array  (PostgreSQL arrays)
     *  - Any remaining unknown object whose class name starts with "org.postgresql"
     *
     * All other values (String, Integer, Long, BigDecimal, LocalDate/Time, …)
     * are returned as-is.
     */
    private Object sanitizeValue(Object value, boolean targetIsPostgres) {

        if (value == null) {
            return null;
        }

        if (targetIsPostgres) {
            return value;
        }

        // Handle org.postgresql.util.PGobject (json, jsonb, hstore, xml, inet …)
        String className = value.getClass().getName();
        if (className.startsWith("org.postgresql")) {
            // PGobject has a getValue() method that returns the raw string representation
            try {
                java.lang.reflect.Method getValue =
                        value.getClass().getMethod("getValue");
                Object raw = getValue.invoke(value);
                return raw != null ? raw.toString() : null;
            } catch (Exception e) {
                log.warn("Could not extract value from PGobject type={}, falling back to toString()", className);
                return value.toString();
            }
        }

        // Handle java.sql.Array (PostgreSQL arrays like int[], text[], etc.)
        if (value instanceof Array sqlArray) {
            try {
                Object arr = sqlArray.getArray();
                if (arr instanceof Object[] objArr) {
                    return Arrays.toString(objArr);
                }
                return arr.toString();
            } catch (SQLException e) {
                log.warn("Could not extract SQL Array value, falling back to toString()");
                return value.toString();
            }
        }

        return value;
    }
}