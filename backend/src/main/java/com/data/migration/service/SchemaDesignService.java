package com.data.migration.service;

import com.data.migration.model.*;

import java.util.List;

public interface SchemaDesignService {

    SchemaOperationResponse createDatabase(
            CreateDatabaseRequest request
    );

    SchemaOperationResponse createSchema(
            CreateSchemaRequest request
    );

    SchemaOperationResponse createTable(
            CreateTableRequest request
    );

    SchemaOperationResponse addColumn(
            AddColumnRequest request
    );

    List<DestinationColumnInfo> getTableColumns(
            SchemaConnectionRequest request,
            String tableName
    );

    List<String> getSupportedColumnTypes(
            DatabaseType dbType
    );

    boolean testConnection(
            SchemaConnectionRequest request
    );

    List<String> getDatabases(
            SchemaConnectionRequest request
    );

    List<String> getSchemas(
            SchemaConnectionRequest request
    );

    List<String> getTables(
            SchemaConnectionRequest request
    );
}
