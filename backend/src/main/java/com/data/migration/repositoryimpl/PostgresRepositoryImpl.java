package com.data.migration.repositoryimpl;

import com.data.migration.repository.PostgresRepository;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Repository
public class PostgresRepositoryImpl
        implements PostgresRepository {

    @Override
    public List<String> getTables(
            JdbcTemplate jdbcTemplate,
            String schemaName) {

        return jdbcTemplate.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = ?
                  AND table_type = 'BASE TABLE'
                ORDER BY table_name
                """,
                String.class,
                schemaName
        );
    }

//    @Override
//    public List<Map<String, Object>> fetchTableData(
//            JdbcTemplate jdbcTemplate,
//            String schemaName,
//            String tableName,
//            int limit,
//            int offset) {
//
//        String sql = String.format(
//                """
//                SELECT *
//                FROM %s.%s
//                LIMIT %d OFFSET %d
//                """,
//                schemaName,
//                tableName,
//                limit,
//                offset
//        );
//
//        return jdbcTemplate.queryForList(sql);
//    }

    @Override
    public List<Map<String, Object>> fetchTableData(
            JdbcTemplate jdbcTemplate,
            String schemaName,
            String tableName,
            int limit,
            int offset) {

        String sql = String.format(
                """
                SELECT *
                FROM %s.%s
                LIMIT %d OFFSET %d
                """,
                schemaName,
                tableName,
                limit,
                offset
        );

        return jdbcTemplate.query(
                sql,
                rs -> {

                    List<Map<String, Object>> rows =
                            new ArrayList<>();

                    ResultSetMetaData meta =
                            rs.getMetaData();

                    int columnCount =
                            meta.getColumnCount();

                    while (rs.next()) {

                        Map<String, Object> row =
                                new LinkedHashMap<>(columnCount);

                        for (int i = 1;
                             i <= columnCount;
                             i++) {

                            String column =
                                    meta.getColumnLabel(i);

                            try {

                                Object value =
                                        getSafeValue(
                                                rs,
                                                meta,
                                                i
                                        );

                                row.put(
                                        column,
                                        value
                                );

                            } catch (Exception ex) {

                                row.put(
                                        column,
                                        null
                                );
                            }
                        }

                        rows.add(row);
                    }

                    return rows;
                }
        );
    }

    private Object getSafeValue(
            ResultSet rs,
            ResultSetMetaData meta,
            int index)
            throws SQLException {

        int sqlType =
                meta.getColumnType(index);

        return switch (sqlType) {

            case Types.DATE,
                 Types.TIMESTAMP,
                 Types.TIMESTAMP_WITH_TIMEZONE,
                 Types.TIME -> {

                try {

                    yield rs.getObject(index);

                } catch (Exception ex) {

                    yield rs.getString(index);
                }
            }

            default -> rs.getObject(index);
        };
    }

    @Override
    public List<Map<String, Object>> fetchTableDataWithColumns(
            JdbcTemplate jdbcTemplate,
            String schemaName,
            String tableName,
            List<String> columns,
            int limit,
            int offset) {

        String columnList = columns.stream()
                .map(c -> "\"" + c + "\"")
                .collect(java.util.stream.Collectors.joining(", "));

        String sql = String.format(
                "SELECT %s FROM %s.%s LIMIT %d OFFSET %d",
                columnList, schemaName, tableName, limit, offset
        );

        return jdbcTemplate.query(
                sql,
                rs -> {
                    List<Map<String, Object>> rows = new ArrayList<>();
                    ResultSetMetaData meta = rs.getMetaData();
                    int columnCount = meta.getColumnCount();
                    while (rs.next()) {
                        Map<String, Object> row = new LinkedHashMap<>(columnCount);
                        for (int i = 1; i <= columnCount; i++) {
                            String col = meta.getColumnLabel(i);
                            try {
                                row.put(col, getSafeValue(rs, meta, i));
                            } catch (Exception ex) {
                                row.put(col, null);
                            }
                        }
                        rows.add(row);
                    }
                    return rows;
                }
        );
    }

    @Override
    public Long getTableCount(
            JdbcTemplate jdbcTemplate,
            String schemaName,
            String tableName) {

        String sql = String.format(
                """
                SELECT COUNT(*)
                FROM %s.%s
                """,
                schemaName,
                tableName
        );

        return jdbcTemplate.queryForObject(
                sql,
                Long.class
        );
    }

    @Override
    public boolean testConnection(
            JdbcTemplate jdbcTemplate) {

        try {

            jdbcTemplate.queryForObject(
                    "SELECT 1",
                    Integer.class
            );

            return true;

        } catch (Exception ex) {

            return false;
        }
    }
}