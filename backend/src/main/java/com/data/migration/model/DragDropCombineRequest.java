package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class DragDropCombineRequest extends SchemaConnectionRequest {

    private String targetTableName;

    private List<TableColumnSelection> sourceTables;

    private CombineStrategy strategy;

    private List<JoinKeyDTO> joinKeys;

    private Boolean createIfNotExists;

    private Boolean execute;
}
