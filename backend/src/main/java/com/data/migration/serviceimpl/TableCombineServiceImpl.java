package com.data.migration.serviceimpl;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.*;
import com.data.migration.schema.SchemaDdlGenerator;
import com.data.migration.schema.SchemaOperations;
import com.data.migration.schema.SchemaProviderFactory;
import com.data.migration.service.TableCombineService;
import com.data.migration.util.ColumnMergePlanner;
import com.data.migration.util.ColumnTypeResolver;
import com.data.migration.util.CombineSqlBuilder;
import com.data.migration.util.DynamicQueryBuilder;
import com.data.migration.util.SqlIdentifierValidator;
import com.data.migration.util.SqlQueryValidator;
import com.data.migration.util.SqlUnionValidator;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.sql.ResultSetMetaData;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class TableCombineServiceImpl
        implements TableCombineService {

    private final SchemaProviderFactory schemaProviderFactory;
    private final CombineSqlBuilder combineSqlBuilder;
    private final DynamicQueryBuilder dynamicQueryBuilder;
    private final ColumnMergePlanner columnMergePlanner;

    @Override
    public CombinePreviewResponse previewDragDrop(
            DragDropCombineRequest request) {

        request.setExecute(false);
        return buildDragDropResponse(request);
    }

    @Override
    public CombinePreviewResponse executeDragDrop(
            DragDropCombineRequest request) {

        request.setExecute(true);
        return buildDragDropResponse(request);
    }

    @Override
    public CombinePreviewResponse previewSql(
            SqlCombineRequest request) {

        request.setExecute(false);
        return buildSqlResponse(request);
    }

    @Override
    public CombinePreviewResponse executeSql(
            SqlCombineRequest request) {

        request.setExecute(true);
        return buildSqlResponse(request);
    }

    @Override
    public List<ColumnDefinitionDTO> mergeTableColumns(
            SchemaConnectionRequest request,
            List<TableColumnSelection> sources) {

        validateConnection(request);
        validateSourceTables(sources);

        Map<String, Map<String, DestinationColumnInfo>> tableColumns =
                loadTableColumns(request, sources);

        List<MergedColumnPlan> plans =
                columnMergePlanner.plan(
                        resolveDbType(request.getDbType()),
                        sources,
                        tableColumns
                );

        return columnMergePlanner.toColumnDefinitions(plans);
    }

    private CombinePreviewResponse buildDragDropResponse(
            DragDropCombineRequest request) {

        validateConnection(request);
        validateSourceTables(request.getSourceTables());

        DatabaseType dbType = resolveDbType(request.getDbType());
        SchemaDdlGenerator ddlGenerator =
                schemaProviderFactory.ddlGenerator(dbType);
        SchemaOperations ops =
                schemaProviderFactory.operations(dbType);

        String targetTable =
                SqlIdentifierValidator.validate(
                        request.getTargetTableName(),
                        "Target table name"
                );

        CombineStrategy strategy =
                request.getStrategy() == null
                        ? CombineStrategy.UNION_ALL
                        : request.getStrategy();

        validateJoinStrategy(strategy, request.getJoinKeys());

        boolean createIfNotExists =
                request.getCreateIfNotExists() == null
                        || request.getCreateIfNotExists();

        boolean execute =
                request.getExecute() != null
                        && request.getExecute();

        Map<String, Map<String, DestinationColumnInfo>> tableColumns =
                loadTableColumns(request, request.getSourceTables());

        List<MergedColumnPlan> mergedPlans =
                columnMergePlanner.plan(
                        dbType,
                        request.getSourceTables(),
                        tableColumns
                );

        List<ColumnDefinitionDTO> mergedColumns =
                columnMergePlanner.toColumnDefinitions(
                        mergedPlans
                );

        String sourceQuery =
                isJoinStrategy(strategy)
                        ? combineSqlBuilder.buildJoinQuery(
                                dbType,
                                request.getDatabase(),
                                request.getSchemaName(),
                                request.getSourceTables(),
                                mergedPlans,
                                request.getJoinKeys(),
                                strategy)
                        : combineSqlBuilder.buildUnionQuery(
                                dbType,
                                request.getDatabase(),
                                request.getSchemaName(),
                                request.getSourceTables(),
                                mergedPlans,
                                strategy);

        String ddl =
                ddlGenerator.generateCreateTable(
                        request.getDatabase(),
                        request.getSchemaName(),
                        targetTable,
                        mergedColumns,
                        null,
                        createIfNotExists
                );

        String insertQuery =
                combineSqlBuilder.buildInsertQuery(
                        dbType,
                        request.getDatabase(),
                        request.getSchemaName(),
                        targetTable,
                        sourceQuery,
                        mergedColumns
                );

        if (!execute) {
            return CombinePreviewResponse.builder()
                    .success(true)
                    .executed(false)
                    .message("Combine preview generated")
                    .ddl(ddl)
                    .sourceQuery(sourceQuery)
                    .insertQuery(insertQuery)
                    .targetTableName(targetTable)
                    .columns(mergedColumns)
                    .build();
        }

        JdbcTemplate jdbc = ops.createJdbcTemplate(request);

        if (ops.tableExists(
                jdbc,
                request.getDatabase(),
                request.getSchemaName(),
                targetTable)
                && !createIfNotExists) {

            throw new MigrationException(
                    "COMBINE_ERROR",
                    "Target table already exists: " + targetTable
            );
        }

        ops.executeDdl(jdbc, ddl);
        int rows = jdbc.update(insertQuery);

        return CombinePreviewResponse.builder()
                .success(true)
                .executed(true)
                .message("Tables combined successfully")
                .ddl(ddl)
                .sourceQuery(sourceQuery)
                .insertQuery(insertQuery)
                .targetTableName(targetTable)
                .columns(mergedColumns)
                .rowsInserted((long) rows)
                .build();
    }

    private CombinePreviewResponse buildSqlResponse(
            SqlCombineRequest request) {

        validateConnection(request);

        DatabaseType dbType = resolveDbType(request.getDbType());
        SchemaDdlGenerator ddlGenerator =
                schemaProviderFactory.ddlGenerator(dbType);
        SchemaOperations ops =
                schemaProviderFactory.operations(dbType);

        String targetTable =
                SqlIdentifierValidator.validate(
                        request.getTargetTableName(),
                        "Target table name"
                );

        String validatedSql =
                SqlQueryValidator.validateSelectQuery(request.getSql());

        SqlUnionValidator.validateUnionQuery(validatedSql);

        boolean createIfNotExists =
                request.getCreateIfNotExists() == null
                        || request.getCreateIfNotExists();

        boolean execute =
                request.getExecute() != null
                        && request.getExecute();

        JdbcTemplate jdbc = ops.createJdbcTemplate(request);

        List<ColumnDefinitionDTO> columns =
                inferColumnsFromQuery(jdbc, dbType, validatedSql);

        String ddl =
                ddlGenerator.generateCreateTable(
                        request.getDatabase(),
                        request.getSchemaName(),
                        targetTable,
                        columns,
                        null,
                        createIfNotExists
                );

        String insertQuery =
                combineSqlBuilder.buildInsertQuery(
                        dbType,
                        request.getDatabase(),
                        request.getSchemaName(),
                        targetTable,
                        validatedSql,
                        columns
                );

        if (!execute) {
            return CombinePreviewResponse.builder()
                    .success(true)
                    .executed(false)
                    .message("SQL combine preview generated")
                    .ddl(ddl)
                    .sourceQuery(validatedSql)
                    .insertQuery(insertQuery)
                    .targetTableName(targetTable)
                    .columns(columns)
                    .build();
        }

        if (ops.tableExists(
                jdbc,
                request.getDatabase(),
                request.getSchemaName(),
                targetTable)
                && !createIfNotExists) {

            throw new MigrationException(
                    "COMBINE_ERROR",
                    "Target table already exists: " + targetTable
            );
        }

        ops.executeDdl(jdbc, ddl);
        int rows = jdbc.update(insertQuery);

        return CombinePreviewResponse.builder()
                .success(true)
                .executed(true)
                .message("Query result table created successfully")
                .ddl(ddl)
                .sourceQuery(validatedSql)
                .insertQuery(insertQuery)
                .targetTableName(targetTable)
                .columns(columns)
                .rowsInserted((long) rows)
                .build();
    }

    @Override
    public String buildSqlQuery(SqlBuildRequest request) {

        validateConnection(request);

        if (request.getTables() == null
                || request.getTables().size() < 2) {

            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Select at least two tables in the query builder"
            );
        }

        CombineStrategy strategy =
                request.getStrategy() == null
                        ? CombineStrategy.UNION_ALL
                        : request.getStrategy();

        return dynamicQueryBuilder.build(
                resolveDbType(request.getDbType()),
                request.getDatabase(),
                request.getSchemaName(),
                request.getTables(),
                strategy,
                request.getJoinKeys()
        );
    }

    private List<ColumnDefinitionDTO> inferColumnsFromQuery(
            JdbcTemplate jdbc,
            DatabaseType dbType,
            String sql) {

        String probeSql =
                "SELECT * FROM ("
                        + sql
                        + ") AS combine_probe LIMIT 1";

        try {

            return jdbc.query(probeSql, rs -> {

                if (!rs.next()) {
                    ResultSetMetaData meta = rs.getMetaData();
                    return extractColumns(meta, dbType);
                }

                ResultSetMetaData meta = rs.getMetaData();
                return extractColumns(meta, dbType);
            });

        } catch (DataAccessException ex) {

            String message = ex.getMostSpecificCause().getMessage();

            if (message != null
                    && message.toLowerCase().contains("union")) {

                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "UNION column types are incompatible. "
                                + "Use the Visual Query Builder and set CAST type "
                                + "(e.g. String) for each column. "
                                + "Details: "
                                + message
                );
            }

            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Query validation failed: "
                            + (message != null ? message : ex.getMessage())
            );
        }
    }

    private List<ColumnDefinitionDTO> extractColumns(
            ResultSetMetaData meta,
            DatabaseType dbType) throws java.sql.SQLException {

        List<ColumnDefinitionDTO> columns = new ArrayList<>();

        for (int i = 1; i <= meta.getColumnCount(); i++) {

            ColumnDefinitionDTO column = new ColumnDefinitionDTO();
            column.setColumnName(meta.getColumnLabel(i));
            column.setDataType(
                    ColumnTypeResolver.toDdlType(
                            dbType,
                            meta.getColumnTypeName(i)
                    )
            );
            column.setNullable(true);
            columns.add(column);
        }

        if (columns.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Query did not return any columns"
            );
        }

        return columns;
    }

    private Map<String, Map<String, DestinationColumnInfo>> loadTableColumns(
            SchemaConnectionRequest request,
            List<TableColumnSelection> sources) {

        SchemaOperations ops =
                schemaProviderFactory.operations(
                        resolveDbType(request.getDbType()));

        JdbcTemplate jdbc = ops.createJdbcTemplate(request);
        Map<String, Map<String, DestinationColumnInfo>> result =
                new LinkedHashMap<>();

        for (TableColumnSelection source : sources) {

            String tableName =
                    SqlIdentifierValidator.validate(
                            source.getTableName(),
                            "Source table name"
                    );

            if (!ops.tableExists(
                    jdbc,
                    request.getDatabase(),
                    request.getSchemaName(),
                    tableName)) {

                throw new MigrationException(
                        "COMBINE_ERROR",
                        "Source table does not exist: " + tableName
                );
            }

            List<DestinationColumnInfo> columns =
                    ops.listColumns(
                            jdbc,
                            request.getDatabase(),
                            request.getSchemaName(),
                            tableName
                    );

            Map<String, DestinationColumnInfo> columnMap =
                    columns.stream()
                            .collect(Collectors.toMap(
                                    DestinationColumnInfo::getColumnName,
                                    c -> c,
                                    (a, b) -> a,
                                    LinkedHashMap::new
                            ));

            result.put(tableName, columnMap);
        }

        return result;
    }

    private void validateSourceTables(
            List<TableColumnSelection> sources) {

        if (sources == null || sources.size() < 2) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Select at least two tables to combine"
            );
        }

        Set<String> uniqueTables = new HashSet<>();

        for (TableColumnSelection source : sources) {

            if (source.getTableName() == null
                    || source.getTableName().isBlank()) {

                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "Each source entry must include a table name"
                );
            }

            String table =
                    SqlIdentifierValidator.validate(
                            source.getTableName(),
                            "Source table name"
                    );

            if (!uniqueTables.add(table)) {
                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "Duplicate source table: " + table
                );
            }
        }
    }

    private void validateJoinStrategy(
            CombineStrategy strategy,
            List<JoinKeyDTO> joinKeys) {

        if (!isJoinStrategy(strategy)) {
            return;
        }

        if (joinKeys == null || joinKeys.isEmpty()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Join keys are required for JOIN combine strategy"
            );
        }

        for (JoinKeyDTO joinKey : joinKeys) {

            if (joinKey.getLeftTable() == null
                    || joinKey.getRightTable() == null
                    || joinKey.getLeftColumn() == null
                    || joinKey.getRightColumn() == null) {

                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "Each join key must include left/right table and column"
                );
            }
        }
    }

    private boolean isJoinStrategy(CombineStrategy strategy) {
        return strategy == CombineStrategy.INNER_JOIN
                || strategy == CombineStrategy.LEFT_JOIN;
    }

    private DatabaseType resolveDbType(DatabaseType dbType) {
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
