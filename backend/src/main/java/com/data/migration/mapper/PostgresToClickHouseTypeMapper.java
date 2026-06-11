package com.data.migration.mapper;

public class PostgresToClickHouseTypeMapper {

    private PostgresToClickHouseTypeMapper() {
    }

    public static String map(
            String postgresType,
            boolean nullable) {

        String type = switch (postgresType.toLowerCase()) {

            case "smallint" -> "Int16";
            case "integer" -> "Int32";
            case "bigint" -> "Int64";

            case "serial" -> "Int32";
            case "bigserial" -> "Int64";

            case "real" -> "Float32";
            case "double precision" -> "Float64";

            case "numeric", "decimal"
                    -> "Decimal(18,4)";

            case "boolean"
                    -> "Bool";

            case "date"
                    -> "Date";

            case "timestamp",
                 "timestamp without time zone",
                 "timestamp with time zone"
                    -> "DateTime64(3)";

            case "uuid"
                    -> "UUID";

            case "json",
                 "jsonb",
                 "text",
                 "varchar",
                 "character varying",
                 "char",
                 "character"
                    -> "String";

            default -> "String";
        };

        return nullable
                ? "Nullable(" + type + ")"
                : type;
    }
}