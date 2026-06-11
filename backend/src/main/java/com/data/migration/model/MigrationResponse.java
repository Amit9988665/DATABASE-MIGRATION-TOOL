package com.data.migration.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MigrationResponse {

        private boolean success;

        private String sourceDatabase;

        private String destinationDatabase;

        private Integer totalTables;

        private Long totalRows;

        private Long migratedRows;

        private Long failedRows;

        private Long durationMs;

}