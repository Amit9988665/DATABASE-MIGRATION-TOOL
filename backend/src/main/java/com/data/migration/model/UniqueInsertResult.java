package com.data.migration.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UniqueInsertResult {

    private boolean success;

    private long insertedRows;

    private long skippedRows;

    private long totalSourceRows;

    private String tableName;

    private long durationMs;
}
