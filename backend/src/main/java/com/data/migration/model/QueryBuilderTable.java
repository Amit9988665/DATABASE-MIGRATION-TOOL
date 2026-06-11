package com.data.migration.model;

import lombok.Data;

import java.util.List;

@Data
public class QueryBuilderTable {

    private String tableName;

    private List<QueryBuilderColumn> columns;
}
