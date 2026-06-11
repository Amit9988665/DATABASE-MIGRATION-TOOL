package com.data.migration.mapper;

import org.springframework.stereotype.Component;

@Component
public class MysqlToClickHouseTypeMapper {

    public static String map(
            String mysqlType) {

        return switch (mysqlType.toLowerCase()) {

            case "tinyint" -> "Int8";

            case "smallint" -> "Int16";

            case "int",
                 "integer" -> "Int32";

            case "bigint" -> "Int64";

            case "float" -> "Float32";

            case "double" -> "Float64";

            case "decimal",
                 "numeric" -> "Decimal(18,2)";

            case "date" -> "Date";

            case "datetime",
                 "timestamp" -> "DateTime";

            case "text",
                 "varchar",
                 "char",
                 "longtext",
                 "mediumtext",
                 "tinytext",
                 "json" -> "String";

            case "boolean",
                 "bit" -> "UInt8";

            default -> "String";
        };
    }
}