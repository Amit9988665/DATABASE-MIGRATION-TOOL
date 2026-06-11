package com.data.migration.model;

import lombok.Data;

@Data
public class ColumnMetadata {

    private String columnName;

    private String postgresType;

    private String clickHouseType;

    private boolean nullable;

    private boolean primaryKey;

    private boolean unique;

    private Integer length;

    private Integer precision;

    private Integer scale;

    private String defaultValue;
}