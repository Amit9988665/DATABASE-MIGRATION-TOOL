package com.data.migration.serviceimpl;

import com.data.migration.model.ColumnDefinitionDTO;
import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.DatabaseMetadata;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.TableMetadata;
import com.data.migration.repository.ClickHouseRepository;
import com.data.migration.schema.SchemaDdlGenerator;
import com.data.migration.schema.SchemaOperations;
import com.data.migration.schema.SchemaProviderFactory;
import com.data.migration.service.SchemaMigrationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class SchemaMigrationServiceImpl
        implements SchemaMigrationService {

    private final ClickHouseRepository clickHouseRepository;
    private final ClickHouseDdlGenerator clickHouseDdlGenerator;
    private final SchemaProviderFactory schemaProviderFactory;

    @Override
    public void migrateSchema(
            JdbcTemplate destinationJdbc,
            String sourceDbType,
            String destinationDbType,
            String databaseName,
            DatabaseMetadata metadata) {

        DatabaseType destType = DatabaseType.valueOf(destinationDbType.toUpperCase());
        SchemaDdlGenerator ddlGenerator = schemaProviderFactory.ddlGenerator(destType);
        SchemaOperations schemaOps = schemaProviderFactory.operations(destType);

        String targetSchema = metadata.getSchemaName() != null && !metadata.getSchemaName().isBlank()
                ? metadata.getSchemaName()
                : "public";

        if (destType == DatabaseType.POSTGRESQL) {
            String createSchemaDdl = ddlGenerator.generateCreateSchema(targetSchema, true);
            schemaOps.executeDdl(destinationJdbc, createSchemaDdl);
        }

        for (TableMetadata table : metadata.getTables()) {
            List<ColumnDefinitionDTO> columnDefs = new ArrayList<>();
            for (ColumnMetadata col : table.getColumns()) {
                columnDefs.add(mapToColumnDefinition(col, sourceDbType, destinationDbType));
            }

            String ddl = ddlGenerator.generateCreateTable(
                    databaseName,
                    targetSchema,
                    table.getTableName(),
                    columnDefs,
                    null, // engine
                    true  // createIfNotExists
            );

            schemaOps.executeDdl(destinationJdbc, ddl);
        }
    }

    private ColumnDefinitionDTO mapToColumnDefinition(
            ColumnMetadata column,
            String sourceDbType,
            String destinationDbType) {

        ColumnDefinitionDTO dto = new ColumnDefinitionDTO();
        dto.setColumnName(column.getColumnName());
        dto.setNullable(column.isNullable());

        String defaultValue = column.getDefaultValue();
        boolean isSerial = false;
        if ("POSTGRESQL".equalsIgnoreCase(destinationDbType) && defaultValue != null && defaultValue.toLowerCase().contains("nextval(")) {
            isSerial = true;
        }

        String targetType;
        if ("POSTGRESQL".equalsIgnoreCase(destinationDbType)) {
            if (isSerial) {
                String srcType = column.getPostgresType().trim().toLowerCase();
                if ("int8".equals(srcType) || "bigint".equals(srcType)) {
                    targetType = "BIGSERIAL";
                } else {
                    targetType = "SERIAL";
                }
            } else {
                if ("MYSQL".equalsIgnoreCase(sourceDbType)) {
                    targetType = mapMysqlToPostgres(column);
                } else {
                    targetType = mapPostgresToPostgres(column);
                }
            }
        } else if ("CLICKHOUSE".equalsIgnoreCase(destinationDbType)) {
            if ("MYSQL".equalsIgnoreCase(sourceDbType)) {
                targetType = com.data.migration.mapper.MysqlToClickHouseTypeMapper.map(column.getPostgresType());
            } else {
                targetType = com.data.migration.mapper.PostgresToClickHouseTypeMapper.map(column.getPostgresType(), column.isNullable());
            }
        } else {
            targetType = column.getPostgresType();
        }

        dto.setDataType(targetType);
        if (isSerial) {
            dto.setDefaultValue(null);
        } else {
            dto.setDefaultValue(column.getDefaultValue());
        }
        return dto;
    }

    private String mapPostgresToPostgres(ColumnMetadata column) {
        String srcType = column.getPostgresType().trim().toLowerCase();
        switch (srcType) {
            case "int4", "integer" -> { return "INTEGER"; }
            case "int8", "bigint" -> { return "BIGINT"; }
            case "int2", "smallint" -> { return "SMALLINT"; }
            case "bool", "boolean" -> { return "BOOLEAN"; }
            case "float4", "real" -> { return "REAL"; }
            case "float8", "double precision" -> { return "DOUBLE PRECISION"; }
            case "text" -> { return "TEXT"; }
            case "uuid" -> { return "UUID"; }
            case "json" -> { return "JSON"; }
            case "jsonb" -> { return "JSONB"; }
            case "date" -> { return "DATE"; }
            case "time", "time without time zone" -> { return "TIME"; }
            case "timestamp", "timestamp without time zone" -> { return "TIMESTAMP"; }
            case "timestamptz", "timestamp with time zone" -> { return "TIMESTAMPTZ"; }
            case "numeric", "decimal" -> {
                if (column.getPrecision() != null && column.getScale() != null) {
                    return "NUMERIC(" + column.getPrecision() + "," + column.getScale() + ")";
                } else if (column.getPrecision() != null) {
                    return "NUMERIC(" + column.getPrecision() + ")";
                } else {
                    return "NUMERIC";
                }
            }
            case "varchar", "character varying" -> {
                if (column.getLength() != null && column.getLength() > 0) {
                    return "VARCHAR(" + column.getLength() + ")";
                } else {
                    return "TEXT";
                }
            }
            case "bpchar", "character" -> {
                if (column.getLength() != null && column.getLength() > 0) {
                    return "VARCHAR(" + column.getLength() + ")";
                } else {
                    return "TEXT";
                }
            }
            default -> {
                return srcType.toUpperCase();
            }
        }
    }

    private String mapMysqlToPostgres(ColumnMetadata column) {
        String srcType = column.getPostgresType().trim().toLowerCase();
        if (srcType.startsWith("int") || srcType.equals("mediumint")) {
            return "INTEGER";
        }
        if (srcType.equals("bigint")) {
            return "BIGINT";
        }
        if (srcType.equals("smallint") || srcType.equals("tinyint")) {
            return "SMALLINT";
        }
        if (srcType.contains("char") || srcType.equals("text") || srcType.equals("mediumtext") || srcType.equals("longtext")) {
            if (column.getLength() != null && column.getLength() > 0 && column.getLength() <= 65535) {
                return "VARCHAR(" + column.getLength() + ")";
            }
            return "TEXT";
        }
        if (srcType.equals("double") || srcType.equals("float")) {
            return "DOUBLE PRECISION";
        }
        if (srcType.equals("decimal")) {
            if (column.getPrecision() != null && column.getScale() != null) {
                return "NUMERIC(" + column.getPrecision() + "," + column.getScale() + ")";
            }
            return "NUMERIC";
        }
        if (srcType.equals("datetime") || srcType.equals("timestamp")) {
            return "TIMESTAMP";
        }
        if (srcType.equals("date")) {
            return "DATE";
        }
        if (srcType.equals("time")) {
            return "TIME";
        }
        if (srcType.equals("boolean") || srcType.equals("bit")) {
            return "BOOLEAN";
        }
        return "TEXT";
    }
}