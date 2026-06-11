package com.data.migration.schema;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.ColumnDefinitionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.util.SqlIdentifierValidator;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class MysqlSchemaDdlGenerator
        implements SchemaDdlGenerator {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "TINYINT", "SMALLINT", "MEDIUMINT", "INT", "INTEGER",
            "BIGINT", "FLOAT", "DOUBLE", "DECIMAL",
            "CHAR", "TEXT", "BLOB",
            "DATE", "TIME", "DATETIME", "TIMESTAMP",
            "BOOLEAN", "JSON"
    );

    private static final Pattern VARCHAR_PATTERN =
            Pattern.compile("^VARCHAR\\(\\d+\\)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern DECIMAL_PATTERN =
            Pattern.compile("^DECIMAL\\(\\d+,\\d+\\)$", Pattern.CASE_INSENSITIVE);

    @Override
    public DatabaseType getDbType() {
        return DatabaseType.MYSQL;
    }

    @Override
    public String generateCreateDatabase(
            String databaseName,
            boolean createIfNotExists) {

        String safeDb =
                SqlIdentifierValidator.validate(
                        databaseName,
                        "Database name"
                );

        return createIfNotExists
                ? "CREATE DATABASE IF NOT EXISTS `" + safeDb + "`"
                : "CREATE DATABASE `" + safeDb + "`";
    }

    @Override
    public String generateCreateSchema(
            String schemaName,
            boolean createIfNotExists) {

        throw new MigrationException(
                "VALIDATION_ERROR",
                "MySQL does not support schema creation. Use database instead."
        );
    }

    @Override
    public String generateCreateTable(
            String databaseName,
            String schemaName,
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

        String safeTable =
                SqlIdentifierValidator.validate(
                        tableName,
                        "Table name"
                );

        List<String> columnDefs = new ArrayList<>();

        for (ColumnDefinitionDTO column : columns) {
            columnDefs.add(buildColumnDefinition(column));
        }

        String resolvedEngine =
                (engine == null || engine.isBlank())
                        ? "InnoDB"
                        : engine.trim();

        StringBuilder ddl = new StringBuilder();

        ddl.append(createIfNotExists
                ? "CREATE TABLE IF NOT EXISTS "
                : "CREATE TABLE ");

        ddl.append("`").append(safeTable).append("` (");
        ddl.append(String.join(", ", columnDefs));
        ddl.append(") ENGINE=").append(resolvedEngine);

        return ddl.toString();
    }

    @Override
    public String generateAddColumn(
            String databaseName,
            String schemaName,
            String tableName,
            ColumnDefinitionDTO column) {

        String safeTable =
                SqlIdentifierValidator.validate(
                        tableName,
                        "Table name"
                );

        return "ALTER TABLE `"
                + safeTable
                + "` ADD COLUMN "
                + buildColumnDefinition(column);
    }

    @Override
    public List<String> supportedColumnTypes() {
        return List.of(
                "INT", "BIGINT", "SMALLINT",
                "VARCHAR(255)", "TEXT",
                "BOOLEAN", "TINYINT(1)",
                "DATETIME", "TIMESTAMP", "DATE",
                "DECIMAL(18,2)",
                "JSON", "DOUBLE"
        );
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

        String type = resolveType(column);

        StringBuilder definition =
                new StringBuilder("`")
                        .append(safeColumn)
                        .append("` ")
                        .append(type);

        if (Boolean.FALSE.equals(column.getNullable())) {
            definition.append(" NOT NULL");
        }

        if (column.getDefaultValue() != null
                && !column.getDefaultValue().isBlank()) {

            definition.append(" DEFAULT ")
                    .append(column.getDefaultValue().trim());
        }

        return definition.toString();
    }

    private String resolveType(
            ColumnDefinitionDTO column) {

        if (column.getDataType() == null
                || column.getDataType().isBlank()) {

            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Column data type is required"
            );
        }

        String type = column.getDataType().trim().toUpperCase();

        if (ALLOWED_TYPES.contains(type)
                || VARCHAR_PATTERN.matcher(type).matches()
                || DECIMAL_PATTERN.matcher(type).matches()) {

            return type;
        }

        throw new MigrationException(
                "VALIDATION_ERROR",
                "Unsupported MySQL column type: "
                        + column.getDataType()
        );
    }
}
