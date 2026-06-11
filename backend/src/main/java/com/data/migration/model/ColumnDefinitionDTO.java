package com.data.migration.model;

import lombok.Data;

@Data
public class ColumnDefinitionDTO {

    private String columnName;

    private String dataType;

    private Boolean nullable;

    private String defaultValue;

    private String sourceTable;

    private String sourceColumn;
}
