package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class SqlBuildRequest extends SchemaConnectionRequest {

    private List<QueryBuilderTable> tables;

    private CombineStrategy strategy;

    private List<JoinKeyDTO> joinKeys;
}
