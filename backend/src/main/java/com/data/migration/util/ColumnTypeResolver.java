package com.data.migration.util;

import com.data.migration.model.DatabaseType;

public final class ColumnTypeResolver {

    private ColumnTypeResolver() {
    }

    public static String toDdlType(
            DatabaseType dbType,
            String rawType) {

        if (rawType == null || rawType.isBlank()) {
            return defaultType(dbType);
        }

        String type = rawType.trim();

        return switch (dbType) {
            case POSTGRESQL -> resolvePostgres(type);
            case MYSQL -> resolveMysql(type);
            case CLICKHOUSE -> resolveClickHouse(type);
        };
    }

    private static String defaultType(DatabaseType dbType) {
        return switch (dbType) {
            case POSTGRESQL -> "TEXT";
            case MYSQL -> "TEXT";
            case CLICKHOUSE -> "String";
        };
    }

    private static String resolvePostgres(String type) {

        return switch (type.toLowerCase()) {
            case "integer", "int", "int4" -> "INTEGER";
            case "bigint", "int8" -> "BIGINT";
            case "smallint", "int2" -> "SMALLINT";
            case "character varying", "varchar" -> "VARCHAR(255)";
            case "text" -> "TEXT";
            case "boolean", "bool" -> "BOOLEAN";
            case "timestamp without time zone", "timestamp" -> "TIMESTAMP";
            case "timestamp with time zone", "timestamptz" -> "TIMESTAMPTZ";
            case "date" -> "DATE";
            case "numeric", "decimal" -> "NUMERIC(18,2)";
            case "double precision" -> "DOUBLE PRECISION";
            case "real" -> "REAL";
            case "uuid" -> "UUID";
            case "json", "jsonb" -> "JSONB";
            default -> type.toUpperCase().contains("CHAR")
                    ? "VARCHAR(255)"
                    : "TEXT";
        };
    }

    private static String resolveMysql(String type) {

        return switch (type.toLowerCase()) {
            case "int", "integer" -> "INT";
            case "bigint" -> "BIGINT";
            case "smallint", "tinyint" -> "SMALLINT";
            case "varchar" -> "VARCHAR(255)";
            case "text", "mediumtext", "longtext" -> "TEXT";
            case "boolean", "tinyint(1)" -> "BOOLEAN";
            case "datetime" -> "DATETIME";
            case "timestamp" -> "TIMESTAMP";
            case "date" -> "DATE";
            case "decimal", "numeric" -> "DECIMAL(18,2)";
            case "double" -> "DOUBLE";
            case "float" -> "FLOAT";
            case "json" -> "JSON";
            default -> type.toUpperCase().contains("CHAR")
                    ? "VARCHAR(255)"
                    : "TEXT";
        };
    }

    private static String resolveClickHouse(String type) {

        if (type.startsWith("Nullable(")) {
            return type;
        }

        if (type.equalsIgnoreCase("String")
                || type.startsWith("Int")
                || type.startsWith("UInt")
                || type.startsWith("Float")
                || type.startsWith("Date")
                || type.equalsIgnoreCase("UUID")
                || type.startsWith("Decimal")) {

            return type;
        }

        return switch (type.toLowerCase()) {
            case "integer", "int", "int4" -> "Int32";
            case "bigint", "int8" -> "Int64";
            case "character varying", "varchar", "text" -> "String";
            case "boolean", "bool" -> "Bool";
            case "timestamp", "datetime" -> "DateTime";
            case "date" -> "Date";
            case "double precision", "double" -> "Float64";
            case "real", "float" -> "Float32";
            case "uuid" -> "UUID";
            case "json", "jsonb" -> "String";
            default -> "String";
        };
    }
}
