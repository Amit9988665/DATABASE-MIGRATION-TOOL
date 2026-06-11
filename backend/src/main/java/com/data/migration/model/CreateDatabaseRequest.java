package com.data.migration.model;

import lombok.Data;
import lombok.EqualsAndHashCode;

@Data
@EqualsAndHashCode(callSuper = true)
public class CreateDatabaseRequest extends SchemaConnectionRequest {

    private String newDatabaseName;

    private Boolean createIfNotExists;
}
