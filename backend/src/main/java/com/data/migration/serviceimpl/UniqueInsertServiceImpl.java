package com.data.migration.serviceimpl;

import com.data.migration.config.JdbcTemplateFactory;
import com.data.migration.metadata.ColumnMetadataBuilder;
import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.UniqueInsertPreviewResponse;
import com.data.migration.model.UniqueInsertRequest;
import com.data.migration.model.UniqueInsertResult;
import com.data.migration.repository.ClickHouseRepository;
import com.data.migration.repository.PostgresRepository;
import com.data.migration.util.ClickHouseInsertSqlBuilder;
import com.data.migration.util.MigrationConstants;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class UniqueInsertServiceImpl {

    private final JdbcTemplateFactory jdbcTemplateFactory;
    private final PostgresRepository postgresRepository;
    private final ClickHouseRepository clickHouseRepository;
    private final ColumnMetadataBuilder columnMetadataBuilder;

    public UniqueInsertPreviewResponse preview(UniqueInsertRequest request) {

        JdbcTemplate sourceJdbc = jdbcTemplateFactory.create(
                request.getSource(), request.getSourceDbType().name());

        JdbcTemplate destJdbc = jdbcTemplateFactory.create(
                request.getDestination(), 
                request.getDestinationDbType() != null ? request.getDestinationDbType().name() : "CLICKHOUSE");

        String schema = resolveSchema(request);

        long sourceCount = postgresRepository.getTableCount(
                sourceJdbc, schema, request.getTableName());

        long destCount = 0;
        long existingCombos = 0;

        boolean isPg = isPostgres(destJdbc);
        String targetSchema = isPg ? schema : request.getDestination().getDatabase();

        boolean destTableExists = clickHouseRepository.tableExists(
                destJdbc,
                targetSchema,
                request.getTableName());

        if (destTableExists) {
            destCount = clickHouseRepository.getTableCount(
                    destJdbc,
                    targetSchema,
                    request.getTableName());

            if (destCount > 0 && request.getUniqueColumns() != null
                    && !request.getUniqueColumns().isEmpty()) {

                Set<String> existing = clickHouseRepository.getExistingPrimaryKeyValues(
                        destJdbc,
                        targetSchema,
                        request.getTableName(),
                        request.getUniqueColumns());
                existingCombos = existing.size();
            }
        }

        long estimated = Math.max(0, sourceCount - existingCombos);

        return UniqueInsertPreviewResponse.builder()
                .tableName(request.getTableName())
                .sourceRowCount(sourceCount)
                .destinationRowCount(destCount)
                .existingCombinations(existingCombos)
                .estimatedNewRows(estimated)
                .selectedColumnCount(request.getUniqueColumns() == null
                        ? 0 : request.getUniqueColumns().size())
                .build();
    }

    public UniqueInsertResult execute(UniqueInsertRequest request) {

        long startMs = System.currentTimeMillis();

        JdbcTemplate sourceJdbc = jdbcTemplateFactory.create(
                request.getSource(), request.getSourceDbType().name());

        JdbcTemplate destJdbc = jdbcTemplateFactory.create(
                request.getDestination(), 
                request.getDestinationDbType() != null ? request.getDestinationDbType().name() : "CLICKHOUSE");

        String schema = resolveSchema(request);
        List<String> columns = request.getUniqueColumns();

        List<ColumnMetadata> colMetadatas = columnMetadataBuilder.buildColumns(
                sourceJdbc, schema, request.getTableName());
        List<String> allColumns = colMetadatas.stream()
                .map(ColumnMetadata::getColumnName)
                .collect(Collectors.toList());

        long sourceCount = postgresRepository.getTableCount(
                sourceJdbc, schema, request.getTableName());

        boolean isPg = isPostgres(destJdbc);
        String targetSchema = isPg ? schema : request.getDestination().getDatabase();
        String destDbType = isPg ? "POSTGRESQL" : "CLICKHOUSE";

        // Load existing value combinations from destination
        Set<String> existingValues = new HashSet<>();
        boolean destExists = clickHouseRepository.tableExists(
                destJdbc,
                targetSchema,
                request.getTableName());

        if (destExists && columns != null && !columns.isEmpty()) {
            long destCount = clickHouseRepository.getTableCount(
                    destJdbc,
                    targetSchema,
                    request.getTableName());
            if (destCount > 0) {
                existingValues = clickHouseRepository.getExistingPrimaryKeyValues(
                        destJdbc,
                        targetSchema,
                        request.getTableName(),
                        columns);
            }
        }

        String insertSql = ClickHouseInsertSqlBuilder.buildInsertSqlForColumns(
                targetSchema,
                request.getTableName(),
                allColumns,
                destDbType);

        long insertedTotal = 0;
        long skippedTotal = 0;
        int offset = 0;

        while (offset < sourceCount) {

            List<Map<String, Object>> rows = postgresRepository.fetchTableDataWithColumns(
                    sourceJdbc, schema, request.getTableName(),
                    allColumns, MigrationConstants.DEFAULT_BATCH_SIZE, offset);

            if (rows.isEmpty()) break;

            final Set<String> seen = existingValues;
            final List<String> key = columns;

            List<Map<String, Object>> newRows = rows.stream()
                    .filter(row -> !seen.contains(buildKey(row, key)))
                    .collect(Collectors.toList());

            long skipped = rows.size() - newRows.size();
            skippedTotal += skipped;

            if (!newRows.isEmpty()) {
                clickHouseRepository.insertBatch(destJdbc, insertSql, newRows);
                // Add newly inserted combos to seen set to avoid duplicates within source
                newRows.forEach(row -> seen.add(buildKey(row, key)));
                insertedTotal += newRows.size();
            }

            offset += MigrationConstants.DEFAULT_BATCH_SIZE;

            log.info("[{}] Batch offset={} → inserted={}, skipped={}",
                    request.getTableName(), offset, newRows.size(), skipped);
        }

        long duration = System.currentTimeMillis() - startMs;

        log.info("[{}] Done — inserted={}, skipped={}, duration={}ms",
                request.getTableName(), insertedTotal, skippedTotal, duration);

        return UniqueInsertResult.builder()
                .success(true)
                .tableName(request.getTableName())
                .totalSourceRows(sourceCount)
                .insertedRows(insertedTotal)
                .skippedRows(skippedTotal)
                .durationMs(duration)
                .build();
    }

    private String buildKey(Map<String, Object> row, List<String> columns) {
        return columns.stream()
                .map(col -> String.valueOf(row.getOrDefault(col, "")))
                .collect(Collectors.joining("|"));
    }

    private String resolveSchema(UniqueInsertRequest request) {
        return (request.getSchemaName() != null && !request.getSchemaName().isBlank())
                ? request.getSchemaName()
                : request.getSource().getDatabase();
    }

    private boolean isPostgres(JdbcTemplate jdbc) {
        try {
            return jdbc.execute((java.sql.Connection c) ->
                c.getMetaData().getDatabaseProductName().toUpperCase().contains("POSTGRESQL"));
        } catch (Exception e) {
            return false;
        }
    }
}
