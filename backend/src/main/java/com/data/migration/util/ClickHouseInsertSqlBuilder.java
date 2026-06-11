package com.data.migration.util;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.TableMetadata;

import java.util.List;
import java.util.stream.Collectors;

public final class ClickHouseInsertSqlBuilder {

    private ClickHouseInsertSqlBuilder() {
    }

    public static String buildInsertSql(
            String databaseName,
            TableMetadata table) {

        String columns =
                table.getColumns()
                        .stream()
                        .map(c -> "`" + c.getColumnName() + "`")
                        .collect(Collectors.joining(","));

        String placeholders =
                table.getColumns()
                        .stream()
                        .map(c -> "?")
                        .collect(Collectors.joining(","));

        return "INSERT INTO %s.`%s` (%s) VALUES (%s)"
                .formatted(databaseName, table.getTableName(), columns, placeholders);
    }

    public static String buildInsertSqlForColumns(
            String databaseName,
            String tableName,
            List<String> selectedColumns) {
        return buildInsertSqlForColumns(databaseName, tableName, selectedColumns, "CLICKHOUSE");
    }

    public static String buildInsertSqlForColumns(
            String databaseName,
            String tableName,
            List<String> selectedColumns,
            String destDbType) {

        if ("POSTGRESQL".equalsIgnoreCase(destDbType)) {
            String schema = (databaseName == null || databaseName.isBlank()) ? "public" : databaseName;
            String columns = selectedColumns.stream()
                    .map(c -> "\"" + c + "\"")
                    .collect(Collectors.joining(","));

            String placeholders = selectedColumns.stream()
                    .map(c -> "?")
                    .collect(Collectors.joining(","));

            return "INSERT INTO \"%s\".\"%s\" (%s) VALUES (%s)"
                    .formatted(schema, tableName, columns, placeholders);
        } else {
            String columns = selectedColumns.stream()
                    .map(c -> "`" + c + "`")
                    .collect(Collectors.joining(","));

            String placeholders = selectedColumns.stream()
                    .map(c -> "?")
                    .collect(Collectors.joining(","));

            return "INSERT INTO %s.`%s` (%s) VALUES (%s)"
                    .formatted(databaseName, tableName, columns, placeholders);
        }
    }
}