package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class SqlCombineRequest extends SchemaConnectionRequest {

    private String targetTableName;

    private String sql;

    private Boolean createIfNotExists;

    private Boolean execute;
}
