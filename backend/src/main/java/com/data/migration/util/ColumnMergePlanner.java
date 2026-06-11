package com.data.migration.util;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.*;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

@Component
public class ColumnMergePlanner {

    public List<MergedColumnPlan> plan(
            DatabaseType dbType,
            List<TableColumnSelection> sources,
            Map<String, Map<String, DestinationColumnInfo>> tableColumns) {

        if (sources == null || sources.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "No source tables provided"
            );
        }

        Map<String, Integer> columnFrequency = new HashMap<>();
        List<TableColumnPair> pairs = new ArrayList<>();

        for (TableColumnSelection source : sources) {

            String tableName =
                    SqlIdentifierValidator.validate(
                            source.getTableName(),
                            "Source table name"
                    );

            Map<String, DestinationColumnInfo> cols =
                    tableColumns.get(tableName);

            if (cols == null) {
                continue;
            }

            Set<String> selected =
                    resolveSelectedColumns(source, cols);

            for (String columnName : selected) {

                DestinationColumnInfo info = cols.get(columnName);

                if (info == null) {
                    throw new MigrationException(
                            "VALIDATION_ERROR",
                            "Column "
                                    + columnName
                                    + " does not exist in table "
                                    + tableName
                    );
                }

                columnFrequency.merge(
                        columnName.toLowerCase(),
                        1,
                        Integer::sum
                );

                pairs.add(
                        new TableColumnPair(
                                tableName,
                                columnName,
                                info
                        )
                );
            }
        }

        if (pairs.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Select at least one column to merge"
            );
        }

        List<MergedColumnPlan> plans = new ArrayList<>();

        for (TableColumnPair pair : pairs) {

            String outputName =
                    buildOutputName(
                            pair.tableName(),
                            pair.columnName(),
                            columnFrequency.get(
                                    pair.columnName().toLowerCase()
                            ) > 1
                    );

            plans.add(
                    MergedColumnPlan.builder()
                            .outputColumnName(outputName)
                            .sourceTable(pair.tableName())
                            .sourceColumn(pair.columnName())
                            .dataType(
                                    ColumnTypeResolver.toDdlType(
                                            dbType,
                                            pair.info().getDataType()
                                    )
                            )
                            .nullable(pair.info().isNullable())
                            .build()
            );
        }

        return plans;
    }

    public List<ColumnDefinitionDTO> toColumnDefinitions(
            List<MergedColumnPlan> plans) {

        return plans.stream()
                .map(plan -> {
                    ColumnDefinitionDTO column =
                            new ColumnDefinitionDTO();
                    column.setColumnName(
                            plan.getOutputColumnName()
                    );
                    column.setDataType(plan.getDataType());
                    column.setNullable(plan.isNullable());
                    column.setSourceTable(
                            plan.getSourceTable()
                    );
                    column.setSourceColumn(
                            plan.getSourceColumn()
                    );
                    return column;
                })
                .toList();
    }

    private String buildOutputName(
            String tableName,
            String columnName,
            boolean duplicateAcrossTables) {

        if (!duplicateAcrossTables) {
            return SqlIdentifierValidator.validate(
                    columnName,
                    "Column name"
            );
        }

        String prefixed =
                tableName.toLowerCase()
                        + "_"
                        + columnName.toLowerCase();

        return SqlIdentifierValidator.validate(
                prefixed,
                "Merged column name"
        );
    }

    private Set<String> resolveSelectedColumns(
            TableColumnSelection source,
            Map<String, DestinationColumnInfo> tableColumnMap) {

        if (source.getColumns() == null
                || source.getColumns().isEmpty()) {

            return tableColumnMap.keySet();
        }

        return source.getColumns()
                .stream()
                .map(c -> SqlIdentifierValidator.validate(
                        c,
                        "Column name"
                ))
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    private record TableColumnPair(
            String tableName,
            String columnName,
            DestinationColumnInfo info
    ) {
    }
}
