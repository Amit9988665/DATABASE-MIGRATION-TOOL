package com.data.migration.serviceimpl;

import com.data.migration.exception.MigrationException;
import com.data.migration.mapper.MysqlToClickHouseTypeMapper;
import com.data.migration.mapper.PostgresToClickHouseTypeMapper;
import com.data.migration.model.ColumnDefinitionDTO;
import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.TableMetadata;
import com.data.migration.util.SqlIdentifierValidator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class ClickHouseDdlGenerator {

    private static final Set<String> ALLOWED_COLUMN_TYPES = Set.of(
            "String", "Int8", "Int16", "Int32", "Int64",
            "UInt8", "UInt16", "UInt32", "UInt64",
            "Float32", "Float64", "Bool",
            "Date", "Date32", "DateTime", "DateTime64",
            "UUID", "IPv4", "IPv6", "JSON"
    );

    private static final Pattern DECIMAL_PATTERN =
            Pattern.compile("^Decimal\\(\\d+,\\d+\\)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern FIXED_STRING_PATTERN =
            Pattern.compile("^FixedString\\(\\d+\\)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern DATETIME64_PATTERN =
            Pattern.compile("^DateTime64\\(\\d+\\)$", Pattern.CASE_INSENSITIVE);

    public String generateCreateDatabase(
            String databaseName,
            boolean createIfNotExists) {

        String safeDb =
                SqlIdentifierValidator.validate(
                        databaseName,
                        "Database name"
                );

        if (createIfNotExists) {
            return "CREATE DATABASE IF NOT EXISTS " + safeDb;
        }

        return "CREATE DATABASE " + safeDb;
    }

    public String generateCreateTable(
            String databaseName,
            String tableName,
            List<ColumnDefinitionDTO> columns,
            String engine,
            boolean createIfNotExists) {

        if (columns == null || columns.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "At least one column is required to create a table"
            );
        }

        String safeDb =
                SqlIdentifierValidator.validate(
                        databaseName,
                        "Database name"
                );

        String safeTable =
                SqlIdentifierValidator.validate(
                        tableName,
                        "Table name"
                );

        String resolvedEngine =
                (engine == null || engine.isBlank())
                        ? "MergeTree"
                        : engine.trim();

        List<String> columnDefs = new ArrayList<>();

        for (ColumnDefinitionDTO column : columns) {
            columnDefs.add(buildColumnDefinition(column));
        }

        StringBuilder ddl = new StringBuilder();

        ddl.append(createIfNotExists
                ? "CREATE TABLE IF NOT EXISTS "
                : "CREATE TABLE ");

        ddl.append(safeDb)
                .append(".`")
                .append(safeTable)
                .append("` (");

        ddl.append(String.join(", ", columnDefs));

        ddl.append(") ENGINE = ")
                .append(resolvedEngine)
                .append("() ORDER BY tuple()");

        return ddl.toString();
    }

    public String generateAddColumn(
            String databaseName,
            String tableName,
            ColumnDefinitionDTO column) {

        String safeDb =
                SqlIdentifierValidator.validate(
                        databaseName,
                        "Database name"
                );

        String safeTable =
                SqlIdentifierValidator.validate(
                        tableName,
                        "Table name"
                );

        return "ALTER TABLE "
                + safeDb
                + ".`"
                + safeTable
                + "` ADD COLUMN IF NOT EXISTS "
                + buildColumnDefinition(column);
    }

    private String buildColumnDefinition(
            ColumnDefinitionDTO column) {

        if (column == null) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Column definition is required"
            );
        }

        String safeColumn =
                SqlIdentifierValidator.validate(
                        column.getColumnName(),
                        "Column name"
                );

        String resolvedType = resolveColumnType(column);

        return "`" + safeColumn + "` " + resolvedType;
    }

    private String resolveColumnType(
            ColumnDefinitionDTO column) {

        if (column.getDataType() == null
                || column.getDataType().isBlank()) {

            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Column data type is required for "
                            + column.getColumnName()
            );
        }

        String baseType = column.getDataType().trim();

        if (baseType.startsWith("Nullable(")
                && baseType.endsWith(")")) {

            String innerType =
                    baseType.substring(
                            "Nullable(".length(),
                            baseType.length() - 1
                    ).trim();

            validateBaseType(innerType);

            return "Nullable(" + innerType + ")";
        }

        validateBaseType(baseType);

        if (Boolean.TRUE.equals(column.getNullable())) {
            return "Nullable(" + baseType + ")";
        }

        return baseType;
    }

    private void validateBaseType(String type) {

        if (ALLOWED_COLUMN_TYPES.contains(type)
                || DECIMAL_PATTERN.matcher(type).matches()
                || FIXED_STRING_PATTERN.matcher(type).matches()
                || DATETIME64_PATTERN.matcher(type).matches()) {

            return;
        }

        throw new MigrationException(
                "VALIDATION_ERROR",
                "Unsupported ClickHouse column type: " + type
        );
    }

    public String generate(
            String sourceDbType,
            String databaseName,
            TableMetadata table) {

        String tableName =
                table.getTableName()
                        .trim()
                        .replace(" ", "_");

        StringBuilder ddl = new StringBuilder();

        ddl.append("CREATE TABLE IF NOT EXISTS ")
                .append(databaseName)
                .append(".`")
                .append(tableName)
                .append("` (");

        List<String> cols = new ArrayList<>();

        for (ColumnMetadata column : table.getColumns()) {

            String clickHouseType;

            if ("MYSQL".equalsIgnoreCase(sourceDbType)) {

                clickHouseType =
                        MysqlToClickHouseTypeMapper.map(
                                column.getPostgresType()
                        );

            } else {

                clickHouseType =
                        PostgresToClickHouseTypeMapper.map(
                                column.getPostgresType(),
                                column.isNullable()
                        );
            }

            cols.add(
                    "`" + column.getColumnName() + "`"
                            + " "
                            + clickHouseType
            );
        }

        ddl.append(String.join(",", cols));

        ddl.append(
                ") ENGINE = MergeTree() ORDER BY tuple()"
        );

        return ddl.toString();
    }
}