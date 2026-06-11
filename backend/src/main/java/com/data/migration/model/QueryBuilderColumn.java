package com.data.migration.model;

import lombok.Data;

@Data
public class QueryBuilderColumn {

    private String columnName;

    private String outputAlias;

    private String castType;
}
