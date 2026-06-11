package com.data.migration.model;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UniqueInsertPreviewResponse {

    private long sourceRowCount;

    private long destinationRowCount;

    private long existingCombinations;

    private long estimatedNewRows;

    private String tableName;

    private int selectedColumnCount;
}
