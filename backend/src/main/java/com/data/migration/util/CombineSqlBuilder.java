package com.data.migration.util;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class CombineSqlBuilder {

    public String buildUnionQuery(
            DatabaseType dbType,
            String database,
            String schemaName,
            List<TableColumnSelection> sources,
            List<MergedColumnPlan> mergedPlans,
            CombineStrategy strategy) {

        if (sources == null || sources.size() < 2) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "At least two source tables are required"
            );
        }

        String unionKeyword =
                strategy == CombineStrategy.UNION
                        ? "UNION"
                        : "UNION ALL";

        List<String> selectParts = new ArrayList<>();

        for (TableColumnSelection source : sources) {

            String tableName =
                    SqlIdentifierValidator.validate(
                            source.getTableName(),
                            "Source table name"
                    );

            selectParts.add(
                    buildSelectForTable(
                            dbType,
                            database,
                            schemaName,
                            tableName,
                            mergedPlans
                    )
            );
        }

        return String.join(" " + unionKeyword + " ", selectParts);
    }

    public String buildJoinQuery(
            DatabaseType dbType,
            String database,
            String schemaName,
            List<TableColumnSelection> sources,
            List<MergedColumnPlan> mergedPlans,
            List<JoinKeyDTO> joinKeys,
            CombineStrategy strategy) {

        if (sources == null || sources.size() < 2) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "At least two source tables are required for JOIN"
            );
        }

        if (joinKeys == null || joinKeys.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "At least one join key is required for JOIN strategy"
            );
        }

        String joinType =
                strategy == CombineStrategy.LEFT_JOIN
                        ? "LEFT JOIN"
                        : "INNER JOIN";

        StringBuilder sql = new StringBuilder("SELECT ");

        List<String> projections = new ArrayList<>();

        for (MergedColumnPlan plan : mergedPlans) {
            projections.add(
                    alias(plan.getSourceTable())
                            + "."
                            + quoteColumn(
                                    dbType,
                                    plan.getSourceColumn()
                            )
                            + " AS "
                            + quoteColumn(
                                    dbType,
                                    plan.getOutputColumnName()
                            )
            );
        }

        sql.append(String.join(", ", projections));

        TableColumnSelection first = sources.get(0);
        String firstTable =
                SqlIdentifierValidator.validate(
                        first.getTableName(),
                        "Source table name"
                );

        sql.append(" FROM ")
                .append(qualifyTable(dbType, database, schemaName, firstTable))
                .append(" ")
                .append(alias(firstTable));

        Set<String> joinedTables = new LinkedHashSet<>();
        joinedTables.add(firstTable);

        for (JoinKeyDTO joinKey : joinKeys) {

            String rightTable =
                    SqlIdentifierValidator.validate(
                            joinKey.getRightTable(),
                            "Right table name"
                    );

            if (joinedTables.contains(rightTable)) {
                continue;
            }

            String leftTable =
                    SqlIdentifierValidator.validate(
                            joinKey.getLeftTable(),
                            "Left table name"
                    );

            String leftColumn =
                    SqlIdentifierValidator.validate(
                            joinKey.getLeftColumn(),
                            "Left join column"
                    );

            String rightColumn =
                    SqlIdentifierValidator.validate(
                            joinKey.getRightColumn(),
                            "Right join column"
                    );

            sql.append(" ")
                    .append(joinType)
                    .append(" ")
                    .append(qualifyTable(dbType, database, schemaName, rightTable))
                    .append(" ")
                    .append(alias(rightTable))
                    .append(" ON ")
                    .append(alias(leftTable))
                    .append(".")
                    .append(quoteColumn(dbType, leftColumn))
                    .append(" = ")
                    .append(alias(rightTable))
                    .append(".")
                    .append(quoteColumn(dbType, rightColumn));

            joinedTables.add(rightTable);
        }

        return sql.toString();
    }

    public String buildInsertQuery(
            DatabaseType dbType,
            String database,
            String schemaName,
            String targetTable,
            String sourceQuery,
            List<ColumnDefinitionDTO> columns) {

        String safeTarget =
                SqlIdentifierValidator.validate(
                        targetTable,
                        "Target table name"
                );

        String columnList =
                columns.stream()
                        .map(c -> quoteColumn(
                                dbType,
                                SqlIdentifierValidator.validate(
                                        c.getColumnName(),
                                        "Column name"
                                )))
                        .collect(Collectors.joining(", "));

        return "INSERT INTO "
                + qualifyTable(dbType, database, schemaName, safeTarget)
                + " ("
                + columnList
                + ") "
                + sourceQuery;
    }

    private String buildSelectForTable(
            DatabaseType dbType,
            String database,
            String schemaName,
            String tableName,
            List<MergedColumnPlan> mergedPlans) {

        LinkedHashMap<String, MergedColumnPlan> outputColumns =
                new LinkedHashMap<>();

        for (MergedColumnPlan plan : mergedPlans) {
            outputColumns.putIfAbsent(
                    plan.getOutputColumnName(),
                    plan
            );
        }

        List<String> projections = new ArrayList<>();

        for (MergedColumnPlan output : outputColumns.values()) {

            if (tableName.equals(output.getSourceTable())) {
                projections.add(
                        quoteColumn(
                                dbType,
                                output.getSourceColumn()
                        )
                                + " AS "
                                + quoteColumn(
                                        dbType,
                                        output.getOutputColumnName()
                                )
                );
            } else {
                projections.add(
                        castNull(dbType, output.getDataType())
                                + " AS "
                                + quoteColumn(
                                        dbType,
                                        output.getOutputColumnName()
                                )
                );
            }
        }

        return "SELECT "
                + String.join(", ", projections)
                + " FROM "
                + qualifyTable(dbType, database, schemaName, tableName);
    }

    private String qualifyTable(
            DatabaseType dbType,
            String database,
            String schemaName,
            String tableName) {

        return switch (dbType) {
            case POSTGRESQL -> "\""
                    + resolveSchema(schemaName)
                    + "\".\""
                    + tableName
                    + "\"";
            case MYSQL -> "`" + tableName + "`";
            case CLICKHOUSE -> database + ".`" + tableName + "`";
        };
    }

    private String quoteColumn(
            DatabaseType dbType,
            String column) {

        return switch (dbType) {
            case POSTGRESQL -> "\"" + column + "\"";
            case MYSQL -> "`" + column + "`";
            case CLICKHOUSE -> "`" + column + "`";
        };
    }

    private String alias(String tableName) {
        return "t_" + tableName.replaceAll("[^a-zA-Z0-9_]", "_");
    }

    private String castNull(
            DatabaseType dbType,
            String dataType) {

        return switch (dbType) {
            case POSTGRESQL -> "CAST(NULL AS " + dataType + ")";
            case MYSQL -> "CAST(NULL AS " + dataType + ")";
            case CLICKHOUSE -> "CAST(NULL AS " + dataType + ")";
        };
    }

    private String resolveSchema(String schemaName) {
        return schemaName == null || schemaName.isBlank()
                ? "public"
                : schemaName;
    }
}
