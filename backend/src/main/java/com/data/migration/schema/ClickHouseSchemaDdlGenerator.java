package com.data.migration.schema;

import com.data.migration.model.ColumnDefinitionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.serviceimpl.ClickHouseDdlGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class ClickHouseSchemaDdlGenerator
        implements SchemaDdlGenerator {

    private final ClickHouseDdlGenerator clickHouseDdlGenerator;

    @Override
    public DatabaseType getDbType() {
        return DatabaseType.CLICKHOUSE;
    }

    @Override
    public String generateCreateDatabase(
            String databaseName,
            boolean createIfNotExists) {

        return clickHouseDdlGenerator.generateCreateDatabase(
                databaseName,
                createIfNotExists
        );
    }

    @Override
    public String generateCreateSchema(
            String schemaName,
            boolean createIfNotExists) {

        throw new UnsupportedOperationException(
                "ClickHouse does not use schemas"
        );
    }

    @Override
    public String generateCreateTable(
            String databaseName,
            String schemaName,
            String tableName,
            List<ColumnDefinitionDTO> columns,
            String engine,
            boolean createIfNotExists) {

        return clickHouseDdlGenerator.generateCreateTable(
                databaseName,
                tableName,
                columns,
                engine,
                createIfNotExists
        );
    }

    @Override
    public String generateAddColumn(
            String databaseName,
            String schemaName,
            String tableName,
            ColumnDefinitionDTO column) {

        return clickHouseDdlGenerator.generateAddColumn(
                databaseName,
                tableName,
                column
        );
    }

    @Override
    public List<String> supportedColumnTypes() {
        return List.of(
                "String",
                "Int8", "Int16", "Int32", "Int64",
                "UInt8", "UInt16", "UInt32", "UInt64",
                "Float32", "Float64",
                "Bool",
                "Date", "Date32", "DateTime", "DateTime64(3)",
                "UUID", "IPv4", "IPv6", "JSON",
                "Decimal(18,2)",
                "FixedString(16)"
        );
    }
}
