package com.data.migration.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MergedColumnPlan {

    private String outputColumnName;

    private String sourceTable;

    private String sourceColumn;

    private String dataType;

    private boolean nullable;
}
