package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SourceRequest
        extends DatabaseConnectionDTO {

    private String schemaName;

    private DatabaseType dbType;

    private String tableName;
}