package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SchemaConnectionRequest extends DatabaseConnectionDTO {

    private DatabaseType dbType = DatabaseType.CLICKHOUSE;

    private String schemaName = "public";
}
