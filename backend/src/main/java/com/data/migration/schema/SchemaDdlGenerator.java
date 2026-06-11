package com.data.migration.schema;

import com.data.migration.model.ColumnDefinitionDTO;
import com.data.migration.model.DatabaseType;

import java.util.List;

public interface SchemaDdlGenerator {

    DatabaseType getDbType();

    String generateCreateDatabase(
            String databaseName,
            boolean createIfNotExists
    );

    String generateCreateSchema(
            String schemaName,
            boolean createIfNotExists
    );

    String generateCreateTable(
            String databaseName,
            String schemaName,
            String tableName,
            List<ColumnDefinitionDTO> columns,
            String engine,
            boolean createIfNotExists
    );

    String generateAddColumn(
            String databaseName,
            String schemaName,
            String tableName,
            ColumnDefinitionDTO column
    );

    List<String> supportedColumnTypes();
}
