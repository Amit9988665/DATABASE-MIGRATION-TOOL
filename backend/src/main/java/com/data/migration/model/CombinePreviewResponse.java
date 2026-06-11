package com.data.migration.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CombinePreviewResponse {

    private boolean success;

    private String message;

    private String ddl;

    private String sourceQuery;

    private String insertQuery;

    private String targetTableName;

    private List<ColumnDefinitionDTO> columns;

    private Boolean executed;

    private Long rowsInserted;
}
