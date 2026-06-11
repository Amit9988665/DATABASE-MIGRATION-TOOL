package com.data.migration.util;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.*;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class DynamicQueryBuilder {

    public String build(
            DatabaseType dbType,
            String database,
            String schemaName,
            List<QueryBuilderTable> tables,
            CombineStrategy strategy,
            List<JoinKeyDTO> joinKeys) {

        if (tables == null || tables.size() < 2) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Select at least two tables in the query builder"
            );
        }

        if (strategy == CombineStrategy.INNER_JOIN
                || strategy == CombineStrategy.LEFT_JOIN) {

            return buildJoinQuery(
                    dbType,
                    database,
                    schemaName,
                    tables,
                    joinKeys,
                    strategy
            );
        }

        return buildUnionQuery(
                dbType,
                database,
                schemaName,
                tables,
                strategy == CombineStrategy.UNION
        );
    }

    private String buildUnionQuery(
            DatabaseType dbType,
            String database,
            String schemaName,
            List<QueryBuilderTable> tables,
            boolean distinctUnion) {

        validateAlignedColumns(tables);

        List<String> selectParts = new ArrayList<>();

        for (QueryBuilderTable table : tables) {

            selectParts.add(
                    buildTableSelect(
                            dbType,
                            database,
                            schemaName,
                            table
                    )
            );
        }

        String unionKeyword = distinctUnion ? "UNION" : "UNION ALL";
        return String.join(" " + unionKeyword + " ", selectParts);
    }

    private String buildJoinQuery(
            DatabaseType dbType,
            String database,
            String schemaName,
            List<QueryBuilderTable> tables,
            List<JoinKeyDTO> joinKeys,
            CombineStrategy strategy) {

        if (joinKeys == null || joinKeys.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Join keys are required for JOIN query builder"
            );
        }

        String joinType =
                strategy == CombineStrategy.LEFT_JOIN
                        ? "LEFT JOIN"
                        : "INNER JOIN";

        QueryBuilderTable first = tables.get(0);
        String firstTable =
                SqlIdentifierValidator.validate(
                        first.getTableName(),
                        "Table name"
                );

        List<String> projections = new ArrayList<>();
        Set<String> added = new LinkedHashSet<>();

        for (QueryBuilderTable table : tables) {

            if (table.getColumns() == null) {
                continue;
            }

            String alias = alias(table.getTableName());

            for (QueryBuilderColumn column : table.getColumns()) {

                String output =
                        column.getOutputAlias() != null
                                && !column.getOutputAlias().isBlank()
                                ? column.getOutputAlias().trim()
                                : column.getColumnName();

                if (!added.add(output)) {
                    continue;
                }

                projections.add(
                        buildProjection(
                                dbType,
                                alias,
                                column,
                                output
                        )
                );
            }
        }

        StringBuilder sql = new StringBuilder("SELECT ");
        sql.append(String.join(", ", projections));
        sql.append(" FROM ")
                .append(qualify(dbType, database, schemaName, firstTable))
                .append(" ")
                .append(alias(firstTable));

        Set<String> joined = new LinkedHashSet<>();
        joined.add(firstTable);

        for (JoinKeyDTO joinKey : joinKeys) {

            String rightTable =
                    SqlIdentifierValidator.validate(
                            joinKey.getRightTable(),
                            "Right table"
                    );

            if (joined.contains(rightTable)) {
                continue;
            }

            String leftTable =
                    SqlIdentifierValidator.validate(
                            joinKey.getLeftTable(),
                            "Left table"
                    );

            sql.append(" ")
                    .append(joinType)
                    .append(" ")
                    .append(qualify(dbType, database, schemaName, rightTable))
                    .append(" ")
                    .append(alias(rightTable))
                    .append(" ON ")
                    .append(alias(leftTable))
                    .append(".")
                    .append(quote(dbType, joinKey.getLeftColumn()))
                    .append(" = ")
                    .append(alias(rightTable))
                    .append(".")
                    .append(quote(dbType, joinKey.getRightColumn()));

            joined.add(rightTable);
        }

        return sql.toString();
    }

    private String buildTableSelect(
            DatabaseType dbType,
            String database,
            String schemaName,
            QueryBuilderTable table) {

        String tableName =
                SqlIdentifierValidator.validate(
                        table.getTableName(),
                        "Table name"
                );

        if (table.getColumns() == null
                || table.getColumns().isEmpty()) {

            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Select at least one column for table: "
                            + tableName
            );
        }

        List<String> projections = new ArrayList<>();

        for (QueryBuilderColumn column : table.getColumns()) {

            String output =
                    column.getOutputAlias() != null
                            && !column.getOutputAlias().isBlank()
                            ? column.getOutputAlias().trim()
                            : column.getColumnName();

            projections.add(
                    buildProjection(
                            dbType,
                            null,
                            column,
                            output
                    )
            );
        }

        return "SELECT "
                + String.join(", ", projections)
                + " FROM "
                + qualify(dbType, database, schemaName, tableName);
    }

    private String buildProjection(
            DatabaseType dbType,
            String tableAlias,
            QueryBuilderColumn column,
            String outputAlias) {

        String columnName =
                SqlIdentifierValidator.validate(
                        column.getColumnName(),
                        "Column name"
                );

        String output =
                SqlIdentifierValidator.validate(
                        outputAlias,
                        "Output alias"
                );

        String source =
                tableAlias == null
                        ? quote(dbType, columnName)
                        : tableAlias + "." + quote(dbType, columnName);

        if (column.getCastType() != null
                && !column.getCastType().isBlank()) {

            source = "CAST("
                    + source
                    + " AS "
                    + column.getCastType().trim()
                    + ")";
        }

        return source + " AS " + quote(dbType, output);
    }

    private void validateAlignedColumns(
            List<QueryBuilderTable> tables) {

        Set<String> expected = null;

        for (QueryBuilderTable table : tables) {

            if (table.getColumns() == null
                    || table.getColumns().isEmpty()) {

                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "Each table must have at least one mapped column"
                );
            }

            Set<String> aliases = new LinkedHashSet<>();

            for (QueryBuilderColumn column : table.getColumns()) {

                String alias =
                        column.getOutputAlias() != null
                                && !column.getOutputAlias().isBlank()
                                ? column.getOutputAlias().trim()
                                : column.getColumnName();

                aliases.add(alias);
            }

            if (expected == null) {
                expected = aliases;
            } else if (!expected.equals(aliases)) {

                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "All UNION branches must expose the same output column names. "
                                + "Table "
                                + table.getTableName()
                                + " columns ["
                                + String.join(", ", aliases)
                                + "] do not match expected ["
                                + String.join(", ", expected)
                                + "]. Use output aliases and CAST types to align them."
                );
            }
        }
    }

    private String qualify(
            DatabaseType dbType,
            String database,
            String schemaName,
            String table) {

        return switch (dbType) {
            case POSTGRESQL -> "\""
                    + resolveSchema(schemaName)
                    + "\".\""
                    + table
                    + "\"";
            case MYSQL -> "`" + table + "`";
            case CLICKHOUSE -> database + ".`" + table + "`";
        };
    }

    private String quote(DatabaseType dbType, String identifier) {

        return switch (dbType) {
            case POSTGRESQL -> "\"" + identifier + "\"";
            case MYSQL -> "`" + identifier + "`";
            case CLICKHOUSE -> "`" + identifier + "`";
        };
    }

    private String alias(String tableName) {
        return "t_" + tableName.replaceAll("[^a-zA-Z0-9_]", "_");
    }

    private String resolveSchema(String schemaName) {
        return schemaName == null || schemaName.isBlank()
                ? "public"
                : schemaName;
    }
}
