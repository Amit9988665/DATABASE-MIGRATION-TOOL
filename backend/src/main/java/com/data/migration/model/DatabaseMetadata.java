package com.data.migration.model;

import lombok.Data;

import java.util.List;

@Data
public class DatabaseMetadata {

    private String databaseName;

    private String schemaName;

    private Integer totalTables;

    private List<TableMetadata> tables;
}