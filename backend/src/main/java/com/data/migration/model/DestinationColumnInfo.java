package com.data.migration.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DestinationColumnInfo {

    private String columnName;

    private String dataType;

    private String defaultExpression;

    private boolean nullable;
}
