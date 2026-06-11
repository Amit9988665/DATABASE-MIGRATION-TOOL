package com.data.migration.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SchemaOperationResponse {

    private boolean success;

    private String message;

    private String ddl;

    private String objectName;

    private Boolean executed;
}
