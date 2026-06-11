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
public class PostgresSchemaDdlGenerator
        implements SchemaDdlGenerator {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "SMALLINT", "INTEGER", "BIGINT", "SERIAL", "BIGSERIAL",
            "REAL", "DOUBLE PRECISION", "NUMERIC", "DECIMAL",
            "BOOLEAN", "TEXT", "UUID", "JSON", "JSONB",
            "DATE", "TIME", "TIMESTAMP", "TIMESTAMPTZ"
    );

    private static final Pattern VARCHAR_PATTERN =
            Pattern.compile("^VARCHAR\\(\\d+\\)$", Pattern.CASE_INSENSITIVE);

    private static final Pattern NUMERIC_PATTERN =
            Pattern.compile("^(NUMERIC|DECIMAL)\\(\\d+,\\d+\\)$", Pattern.CASE_INSENSITIVE);

    @Override
    public DatabaseType getDbType() {
        return DatabaseType.POSTGRESQL;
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

        return "CREATE DATABASE "
                + quoteIdentifier(safeDb)
                + (createIfNotExists ? "" : "");
    }

    @Override
    public String generateCreateSchema(
            String schemaName,
            boolean createIfNotExists) {

        String safeSchema =
                SqlIdentifierValidator.validate(
                        schemaName,
                        "Schema name"
                );

        return createIfNotExists
                ? "CREATE SCHEMA IF NOT EXISTS " + quoteIdentifier(safeSchema)
                : "CREATE SCHEMA " + quoteIdentifier(safeSchema);
    }

    @Override
    public String generateCreateTable(
            String databaseName,
            String schemaName,
            String tableName,
            List<ColumnDefinitionDTO> columns,
            String engine,
            boolean createIfNotExists) {

        validateColumns(columns);

        String safeSchema =
                SqlIdentifierValidator.validate(
                        resolveSchema(schemaName),
                        "Schema name"
                );

        String safeTable =
                SqlIdentifierValidator.validate(
                        tableName,
                        "Table name"
                );

        List<String> columnDefs = new ArrayList<>();

        for (ColumnDefinitionDTO column : columns) {
            columnDefs.add(buildColumnDefinition(column));
        }

        StringBuilder ddl = new StringBuilder();

        ddl.append(createIfNotExists
                ? "CREATE TABLE IF NOT EXISTS "
                : "CREATE TABLE ");

        ddl.append(quoteIdentifier(safeSchema))
                .append(".")
                .append(quoteIdentifier(safeTable))
                .append(" (");

        ddl.append(String.join(", ", columnDefs));
        ddl.append(")");

        return ddl.toString();
    }

    @Override
    public String generateAddColumn(
            String databaseName,
            String schemaName,
            String tableName,
            ColumnDefinitionDTO column) {

        String safeSchema =
                SqlIdentifierValidator.validate(
                        resolveSchema(schemaName),
                        "Schema name"
                );

        String safeTable =
                SqlIdentifierValidator.validate(
                        tableName,
                        "Table name"
                );

        return "ALTER TABLE "
                + quoteIdentifier(safeSchema)
                + "."
                + quoteIdentifier(safeTable)
                + " ADD COLUMN "
                + buildColumnDefinition(column);
    }

    @Override
    public List<String> supportedColumnTypes() {
        return List.of(
                "SERIAL", "BIGSERIAL",
                "INTEGER", "BIGINT", "SMALLINT",
                "VARCHAR(255)", "TEXT",
                "BOOLEAN",
                "TIMESTAMP", "TIMESTAMPTZ", "DATE",
                "NUMERIC(18,2)",
                "UUID", "JSONB"
        );
    }

    private void validateColumns(
            List<ColumnDefinitionDTO> columns) {

        if (columns == null || columns.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "At least one column is required to create a table"
            );
        }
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
                new StringBuilder(quoteIdentifier(safeColumn))
                        .append(" ")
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
                || NUMERIC_PATTERN.matcher(type).matches()) {

            return type;
        }

        throw new MigrationException(
                "VALIDATION_ERROR",
                "Unsupported PostgreSQL column type: "
                        + column.getDataType()
        );
    }

    private String resolveSchema(String schemaName) {
        return schemaName == null || schemaName.isBlank()
                ? "public"
                : schemaName;
    }

    private String quoteIdentifier(String identifier) {
        return "\"" + identifier + "\"";
    }
}
