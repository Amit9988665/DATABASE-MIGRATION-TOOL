package com.data.migration.model;

import lombok.Data;

import java.util.List;

@Data
public class UniqueInsertRequest {

    private DatabaseConnectionDTO source;

    private DatabaseConnectionDTO destination;

    private DatabaseType sourceDbType;

    private DatabaseType destinationDbType;

    private String schemaName;

    private String tableName;

    private List<String> uniqueColumns;
}
