package com.data.migration.schema;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.DatabaseType;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class SchemaProviderFactory {

    private final Map<DatabaseType, SchemaDdlGenerator> ddlGenerators;
    private final Map<DatabaseType, SchemaOperations> operations;

    public SchemaProviderFactory(
            List<SchemaDdlGenerator> ddlGeneratorList,
            List<SchemaOperations> operationsList) {

        this.ddlGenerators =
                ddlGeneratorList.stream()
                        .collect(Collectors.toMap(
                                SchemaDdlGenerator::getDbType,
                                Function.identity()
                        ));

        this.operations =
                operationsList.stream()
                        .collect(Collectors.toMap(
                                SchemaOperations::getDbType,
                                Function.identity()
                        ));
    }

    public SchemaDdlGenerator ddlGenerator(
            DatabaseType dbType) {

        SchemaDdlGenerator generator =
                ddlGenerators.get(resolveDbType(dbType));

        if (generator == null) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Unsupported database type: " + dbType
            );
        }

        return generator;
    }

    public SchemaOperations operations(
            DatabaseType dbType) {

        SchemaOperations ops =
                operations.get(resolveDbType(dbType));

        if (ops == null) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Unsupported database type: " + dbType
            );
        }

        return ops;
    }

    private DatabaseType resolveDbType(
            DatabaseType dbType) {

        if (dbType == null) {
            return DatabaseType.CLICKHOUSE;
        }

        return dbType;
    }
}
