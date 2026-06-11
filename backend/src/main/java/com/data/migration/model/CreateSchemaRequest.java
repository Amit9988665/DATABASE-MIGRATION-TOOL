package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class CreateSchemaRequest extends SchemaConnectionRequest {

    private String newSchemaName;

    private Boolean createIfNotExists;
}
