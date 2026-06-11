package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class AddColumnRequest extends SchemaConnectionRequest {

    private String tableName;

    private ColumnDefinitionDTO column;

    private Boolean execute;
}
