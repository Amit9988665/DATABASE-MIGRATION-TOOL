package com.data.migration.serviceimpl;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.*;
import com.data.migration.schema.SchemaDdlGenerator;
import com.data.migration.schema.SchemaOperations;
import com.data.migration.schema.SchemaProviderFactory;
import com.data.migration.service.SchemaDesignService;
import com.data.migration.util.SqlIdentifierValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SchemaDesignServiceImpl
        implements SchemaDesignService {

    private final SchemaProviderFactory schemaProviderFactory;

    @Override
    public SchemaOperationResponse createDatabase(
            CreateDatabaseRequest request) {

        validateConnection(request);

        DatabaseType dbType = resolveDbType(request.getDbType());
        SchemaDdlGenerator ddlGenerator =
                schemaProviderFactory.ddlGenerator(dbType);
        SchemaOperations ops =
                schemaProviderFactory.operations(dbType);

        String databaseName =
                SqlIdentifierValidator.validate(
                        request.getNewDatabaseName(),
                        "New database name"
                );

        boolean createIfNotExists =
                request.getCreateIfNotExists() == null
                        || request.getCreateIfNotExists();

        String ddl =
                ddlGenerator.generateCreateDatabase(
                        databaseName,
                        createIfNotExists
                );

        JdbcTemplate adminJdbc =
                ops.createAdminJdbcTemplate(request);

        if (ops.databaseExists(adminJdbc, databaseName)) {

            if (!createIfNotExists) {
                throw new MigrationException(
                        "SCHEMA_ERROR",
                        "Database already exists: " + databaseName
                );
            }

            return SchemaOperationResponse.builder()
                    .success(true)
                    .executed(false)
                    .ddl(ddl)
                    .objectName(databaseName)
                    .message("Database already exists — skipped")
                    .build();
        }

        ops.executeDdl(adminJdbc, ddl);

        return SchemaOperationResponse.builder()
                .success(true)
                .executed(true)
                .ddl(ddl)
                .objectName(databaseName)
                .message("Database created successfully")
                .build();
    }

    @Override
    public SchemaOperationResponse createSchema(
            CreateSchemaRequest request) {

        validateConnection(request);

        if (request.getDbType() != DatabaseType.POSTGRESQL) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Schema creation is only supported for PostgreSQL"
            );
        }

        SchemaDdlGenerator ddlGenerator =
                schemaProviderFactory.ddlGenerator(DatabaseType.POSTGRESQL);
        SchemaOperations ops =
                schemaProviderFactory.operations(DatabaseType.POSTGRESQL);

        String schemaName =
                SqlIdentifierValidator.validate(
                        request.getNewSchemaName(),
                        "New schema name"
                );

        boolean createIfNotExists =
                request.getCreateIfNotExists() == null
                        || request.getCreateIfNotExists();

        String ddl =
                ddlGenerator.generateCreateSchema(
                        schemaName,
                        createIfNotExists
                );

        JdbcTemplate jdbc = ops.createJdbcTemplate(request);

        if (ops.schemaExists(jdbc, schemaName)
                && !createIfNotExists) {

            throw new MigrationException(
                    "SCHEMA_ERROR",
                    "Schema already exists: " + schemaName
            );
        }

        ops.executeDdl(jdbc, ddl);

        return SchemaOperationResponse.builder()
                .success(true)
                .executed(true)
                .ddl(ddl)
                .objectName(schemaName)
                .message("Schema created successfully")
                .build();
    }

    @Override
    public SchemaOperationResponse createTable(
            CreateTableRequest request) {

        validateConnection(request);

        DatabaseType dbType = resolveDbType(request.getDbType());
        SchemaDdlGenerator ddlGenerator =
                schemaProviderFactory.ddlGenerator(dbType);
        SchemaOperations ops =
                schemaProviderFactory.operations(dbType);

        String tableName =
                SqlIdentifierValidator.validate(
                        request.getTableName(),
                        "Table name"
                );

        boolean createIfNotExists =
                request.getCreateIfNotExists() == null
                        || request.getCreateIfNotExists();

        boolean execute =
                request.getExecute() == null
                        || request.getExecute();

        String ddl =
                ddlGenerator.generateCreateTable(
                        request.getDatabase(),
                        request.getSchemaName(),
                        tableName,
                        request.getColumns(),
                        request.getEngine(),
                        createIfNotExists
                );

        if (!execute) {
            return SchemaOperationResponse.builder()
                    .success(true)
                    .executed(false)
                    .ddl(ddl)
                    .objectName(tableName)
                    .message("DDL preview generated")
                    .build();
        }

        JdbcTemplate jdbc = ops.createJdbcTemplate(request);

        if (ops.tableExists(
                jdbc,
                request.getDatabase(),
                request.getSchemaName(),
                tableName)
                && !createIfNotExists) {

            throw new MigrationException(
                    "SCHEMA_ERROR",
                    "Table already exists: " + tableName
            );
        }

        ops.executeDdl(jdbc, ddl);

        return SchemaOperationResponse.builder()
                .success(true)
                .executed(true)
                .ddl(ddl)
                .objectName(tableName)
                .message("Table created successfully")
                .build();
    }

    @Override
    public SchemaOperationResponse addColumn(
            AddColumnRequest request) {

        validateConnection(request);

        if (request.getColumn() == null) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Column definition is required"
            );
        }

        DatabaseType dbType = resolveDbType(request.getDbType());
        SchemaDdlGenerator ddlGenerator =
                schemaProviderFactory.ddlGenerator(dbType);
        SchemaOperations ops =
                schemaProviderFactory.operations(dbType);

        String tableName =
                SqlIdentifierValidator.validate(
                        request.getTableName(),
                        "Table name"
                );

        boolean execute =
                request.getExecute() == null
                        || request.getExecute();

        String ddl =
                ddlGenerator.generateAddColumn(
                        request.getDatabase(),
                        request.getSchemaName(),
                        tableName,
                        request.getColumn()
                );

        if (!execute) {
            return SchemaOperationResponse.builder()
                    .success(true)
                    .executed(false)
                    .ddl(ddl)
                    .objectName(request.getColumn().getColumnName())
                    .message("DDL preview generated")
                    .build();
        }

        JdbcTemplate jdbc = ops.createJdbcTemplate(request);

        if (!ops.tableExists(
                jdbc,
                request.getDatabase(),
                request.getSchemaName(),
                tableName)) {

            throw new MigrationException(
                    "SCHEMA_ERROR",
                    "Table does not exist: " + tableName
            );
        }

        ops.executeDdl(jdbc, ddl);

        return SchemaOperationResponse.builder()
                .success(true)
                .executed(true)
                .ddl(ddl)
                .objectName(request.getColumn().getColumnName())
                .message("Column added successfully")
                .build();
    }

    @Override
    public List<DestinationColumnInfo> getTableColumns(
            SchemaConnectionRequest request,
            String tableName) {

        validateConnection(request);

        DatabaseType dbType = resolveDbType(request.getDbType());
        SchemaOperations ops =
                schemaProviderFactory.operations(dbType);

        String safeTable =
                SqlIdentifierValidator.validate(
                        tableName,
                        "Table name"
                );

        JdbcTemplate jdbc = ops.createJdbcTemplate(request);

        if (!ops.tableExists(
                jdbc,
                request.getDatabase(),
                request.getSchemaName(),
                safeTable)) {

            throw new MigrationException(
                    "SCHEMA_ERROR",
                    "Table does not exist: " + safeTable
            );
        }

        return ops.listColumns(
                jdbc,
                request.getDatabase(),
                request.getSchemaName(),
                safeTable
        );
    }

    @Override
    public List<String> getSupportedColumnTypes(
            DatabaseType dbType) {

        return schemaProviderFactory
                .ddlGenerator(resolveDbType(dbType))
                .supportedColumnTypes();
    }

    @Override
    public boolean testConnection(
            SchemaConnectionRequest request) {

        validateConnection(request);

        return schemaProviderFactory
                .operations(resolveDbType(request.getDbType()))
                .testConnection(request);
    }

    @Override
    public List<String> getDatabases(
            SchemaConnectionRequest request) {

        validateConnection(request);
        SchemaOperations ops =
                schemaProviderFactory.operations(
                        resolveDbType(request.getDbType()));

        return ops.listDatabases(
                ops.createJdbcTemplate(request)
        );
    }

    @Override
    public List<String> getSchemas(
            SchemaConnectionRequest request) {

        validateConnection(request);
        SchemaOperations ops =
                schemaProviderFactory.operations(
                        resolveDbType(request.getDbType()));

        return ops.listSchemas(
                ops.createJdbcTemplate(request)
        );
    }

    @Override
    public List<String> getTables(
            SchemaConnectionRequest request) {

        validateConnection(request);
        SchemaOperations ops =
                schemaProviderFactory.operations(
                        resolveDbType(request.getDbType()));

        return ops.listTables(
                ops.createJdbcTemplate(request),
                request.getDatabase(),
                request.getSchemaName()
        );
    }

    private DatabaseType resolveDbType(
            DatabaseType dbType) {

        return dbType == null
                ? DatabaseType.CLICKHOUSE
                : dbType;
    }

    private void validateConnection(
            SchemaConnectionRequest connection) {

        if (connection == null) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Connection details are required"
            );
        }

        if (connection.getHost() == null
                || connection.getHost().isBlank()) {

            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Host is required"
            );
        }

        if (connection.getPort() == null) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Port is required"
            );
        }

        if (connection.getDatabase() == null
                || connection.getDatabase().isBlank()) {

            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Database is required"
            );
        }
    }
}
