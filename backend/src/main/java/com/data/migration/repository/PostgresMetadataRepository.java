package com.data.migration.repository;

import com.data.migration.model.DatabaseMetadata;

public interface PostgresMetadataRepository {

    DatabaseMetadata loadDatabaseMetadata(
            String schemaName
    );
}