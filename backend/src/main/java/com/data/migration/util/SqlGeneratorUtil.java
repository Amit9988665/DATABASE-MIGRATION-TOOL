package com.data.migration.util;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.TableMetadata;

import java.util.stream.Collectors;

public final class SqlGeneratorUtil {

    private SqlGeneratorUtil() {
    }

    public static String createDatabaseSql(
            String databaseName) {

        return """
                CREATE DATABASE IF NOT EXISTS %s
                """
                .formatted(databaseName);
    }

    public static String createTableSql(
            String databaseName,
            TableMetadata table) {

        String columns =
                table.getColumns()
                        .stream()
                        .map(SqlGeneratorUtil::columnDefinition)
                        .collect(Collectors.joining(",\n"));

        return """
                CREATE TABLE IF NOT EXISTS %s.%s
                (
                %s
                )
                ENGINE = MergeTree()
                ORDER BY tuple()
                """
                .formatted(
                        databaseName,
                        table.getTableName(),
                        columns
                );
    }

    private static String columnDefinition(
            ColumnMetadata column) {

        return column.getColumnName()
                + " "
                + column.getClickHouseType();
    }
}