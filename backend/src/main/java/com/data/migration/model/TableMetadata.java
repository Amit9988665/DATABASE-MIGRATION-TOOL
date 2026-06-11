package com.data.migration.model;

import lombok.Data;

import java.util.List;

@Data
public class TableMetadata {

    private String tableName;

    private String schemaName;

    private Long rowCount;

    private List<ColumnMetadata> columns;

    private List<String> primaryKeys;
}