package com.data.migration.service;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.SourceRequest;

import java.util.List;

public interface SourceMetadataService {

    List<String> getDatabases(
            SourceRequest request
    );

    List<String> getTables(
            SourceRequest request
    );

    List<String> getSchemas(
            SourceRequest request
    );

    List<String> getSchemaTables(
            SourceRequest request
    );

    List<ColumnMetadata> getTableColumns(
            SourceRequest request
    );
}