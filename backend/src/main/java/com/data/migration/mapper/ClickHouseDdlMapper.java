package com.data.migration.mapper;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.TableMetadata;

import java.util.stream.Collectors;

public final class ClickHouseDdlMapper {

    private ClickHouseDdlMapper() {
    }

    public static String buildCreateTableSql(
            String databaseName,
            TableMetadata table) {

        String columns =
                table.getColumns()
                        .stream()
                        .map(ClickHouseDdlMapper::buildColumn)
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

    private static String buildColumn(
            ColumnMetadata column) {

        return column.getColumnName()
                + " "
                + PostgresToClickHouseTypeMapper.map(
                        column.getPostgresType(),
                        column.isNullable()
                );
    }
}