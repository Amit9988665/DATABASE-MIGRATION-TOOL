package com.data.migration.model;

import lombok.Data;

import java.util.List;

@Data
public class TableColumnSelection {

    private String tableName;

    private List<String> columns;

    private List<String> primaryColumns;
}
