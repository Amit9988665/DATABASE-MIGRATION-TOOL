package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class CreateTableRequest extends SchemaConnectionRequest {

    private String tableName;

    private List<ColumnDefinitionDTO> columns;

    private String engine;

    private Boolean createIfNotExists;

    private Boolean execute;
}
