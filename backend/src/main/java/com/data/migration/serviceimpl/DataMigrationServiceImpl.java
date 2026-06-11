package com.data.migration.serviceimpl;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.DatabaseMetadata;
import com.data.migration.model.TableColumnSelection;
import com.data.migration.model.TableMetadata;
import com.data.migration.repository.ClickHouseRepository;
import com.data.migration.repository.PostgresRepository;
import com.data.migration.service.DataMigrationService;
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

@Service
@Slf4j
@RequiredArgsConstructor
public class DataMigrationServiceImpl
        implements DataMigrationService {

    private final PostgresRepository postgresRepository;

    private final ClickHouseRepository clickHouseRepository;

    @Override
    public void migrateData(
            JdbcTemplate sourceJdbc,
            JdbcTemplate clickHouseJdbc,
            String databaseName,
            DatabaseMetadata metadata,
            boolean incrementalMode) {

        migrateData(sourceJdbc, clickHouseJdbc, databaseName, metadata, incrementalMode, null);
    }

    public void migrateData(
            JdbcTemplate sourceJdbc,
            JdbcTemplate clickHouseJdbc,
            String databaseName,
            DatabaseMetadata metadata,
            boolean incrementalMode,
            List<TableColumnSelection> columnSelections) {

        if (metadata == null ||
                metadata.getTables() == null ||
                metadata.getTables().isEmpty()) {

            log.warn("No tables available for migration");
            return;
        }

        Map<String, List<String>> selectionMap = columnSelections == null
                ? Map.of()
                : columnSelections.stream()
                        .filter(s -> s.getColumns() != null && !s.getColumns().isEmpty())
                        .collect(Collectors.toMap(
                                TableColumnSelection::getTableName,
                                TableColumnSelection::getColumns
                        ));

        Map<String, List<String>> primaryKeyMap = columnSelections == null
                ? Map.of()
                : columnSelections.stream()
                        .filter(s -> s.getPrimaryColumns() != null && !s.getPrimaryColumns().isEmpty())
                        .collect(Collectors.toMap(
                                TableColumnSelection::getTableName,
                                TableColumnSelection::getPrimaryColumns
                        ));

        for (TableMetadata table : metadata.getTables()) {

            List<String> selectedCols = selectionMap.get(table.getTableName());
            List<String> customPrimaryCols = primaryKeyMap.get(table.getTableName());

            migrateTable(
                    sourceJdbc,
                    clickHouseJdbc,
                    databaseName,
                    table,
                    incrementalMode,
                    selectedCols,
                    customPrimaryCols
            );
        }
    }

    private void migrateTable(
            JdbcTemplate sourceJdbc,
            JdbcTemplate clickHouseJdbc,
            String databaseName,
            TableMetadata table,
            boolean incrementalMode,
            List<String> selectedColumns,
            List<String> customPrimaryColumns) {

        try {

            String schemaName = table.getSchemaName();
            boolean isPg = isPostgres(clickHouseJdbc);
            String destDbType = isPg ? "POSTGRESQL" : "CLICKHOUSE";
            String targetSchema = isPg ? table.getSchemaName() : databaseName;

            // Columns to migrate: user-selected or all
            List<String> columnsToMigrate = (selectedColumns != null && !selectedColumns.isEmpty())
                    ? selectedColumns
                    : table.getColumns().stream()
                            .map(c -> c.getColumnName())
                            .collect(Collectors.toList());

            // Uniqueness key:
            //   • If incrementalMode + user selected specific primary columns → those columns ARE the uniqueness key
            //   • Else if incrementalMode + PKs exist → PKs are the uniqueness key
            //   • Else if incrementalMode and selectedColumns specified → fallback to selectedColumns
            //   • Else → no uniqueness check, insert everything
            List<String> uniquenessKey;
            if (incrementalMode) {
                if (customPrimaryColumns != null && !customPrimaryColumns.isEmpty()) {
                    uniquenessKey = customPrimaryColumns;
                } else if (table.getPrimaryKeys() != null && !table.getPrimaryKeys().isEmpty()) {
                    uniquenessKey = table.getPrimaryKeys().stream()
                            .filter(columnsToMigrate::contains)
                            .collect(Collectors.toList());
                } else if (selectedColumns != null && !selectedColumns.isEmpty()) {
                    uniquenessKey = selectedColumns;
                } else {
                    uniquenessKey = List.of();
                }
            } else {
                uniquenessKey = List.of();
            }

            // Load existing value-combinations from destination for the uniqueness key
            Set<String> existingValues = new HashSet<>();
            if (!uniquenessKey.isEmpty()) {
                long destCount = clickHouseRepository.getTableCount(
                        clickHouseJdbc, targetSchema, table.getTableName());
                if (destCount > 0) {
                    existingValues = clickHouseRepository.getExistingPrimaryKeyValues(
                            clickHouseJdbc, targetSchema, table.getTableName(), uniquenessKey);
                    log.info("Uniqueness check on columns {} — {} existing combinations in {}",
                            uniquenessKey, existingValues.size(), table.getTableName());
                }
            }

            long totalRows = postgresRepository.getTableCount(
                    sourceJdbc, schemaName, table.getTableName());

            log.info("Migrating table {} ({} source rows, {} columns selected)",
                    table.getTableName(), totalRows, columnsToMigrate.size());

            String insertSql = ClickHouseInsertSqlBuilder.buildInsertSqlForColumns(
                    targetSchema, table.getTableName(), columnsToMigrate, destDbType);

            int offset = 0;

            while (offset < totalRows) {

                List<Map<String, Object>> rows =
                        postgresRepository.fetchTableDataWithColumns(
                                sourceJdbc, schemaName, table.getTableName(),
                                columnsToMigrate, MigrationConstants.DEFAULT_BATCH_SIZE, offset);

                if (rows.isEmpty()) break;

                // Skip rows whose uniqueness-key combination already exists in destination
                if (!uniquenessKey.isEmpty() && !existingValues.isEmpty()) {
                    final Set<String> seen = existingValues;
                    final List<String> key = uniquenessKey;
                    rows = rows.stream()
                            .filter(row -> !seen.contains(buildPkKey(row, key)))
                            .collect(Collectors.toList());
                }

                if (!rows.isEmpty()) {
                    clickHouseRepository.insertBatch(clickHouseJdbc, insertSql, rows);
                }

                offset += MigrationConstants.DEFAULT_BATCH_SIZE;

                log.info("Processed {} / {} rows from table {} ({} new in this batch)",
                        Math.min(offset, totalRows), totalRows, table.getTableName(), rows.size());
            }

            log.info("Completed migration for table {}", table.getTableName());

            if (isPg) {
                syncPostgresSequences(clickHouseJdbc, databaseName, table.getTableName(), table);
            }

        } catch (Exception ex) {
            log.error("Failed migration for table {}", table.getTableName(), ex);
        }
    }

    private String buildPkKey(Map<String, Object> row, List<String> pkColumns) {
        return pkColumns.stream()
                .map(col -> String.valueOf(row.getOrDefault(col, "")))
                .collect(Collectors.joining("|"));
    }

    private boolean isPostgres(JdbcTemplate jdbc) {
        try {
            return jdbc.execute((java.sql.Connection c) ->
                c.getMetaData().getDatabaseProductName().toUpperCase().contains("POSTGRESQL"));
        } catch (Exception e) {
            return false;
        }
    }

    private void syncPostgresSequences(JdbcTemplate jdbc, String schemaName, String tableName, TableMetadata table) {
        try {
            String schema = (schemaName == null || schemaName.isBlank()) ? "public" : schemaName;
            for (ColumnMetadata col : table.getColumns()) {
                String def = col.getDefaultValue();
                if (def != null && def.toLowerCase().contains("nextval(")) {
                    String colName = col.getColumnName();
                    String pgSeqQuery = String.format("SELECT pg_get_serial_sequence('\"%s\".\"%s\"', '%s')", schema, tableName, colName);
                    String seqName = jdbc.queryForObject(pgSeqQuery, String.class);
                    if (seqName != null && !seqName.isBlank()) {
                        String syncSql = String.format(
                            "SELECT setval('%s', COALESCE(max(\"%s\"), 1)) FROM \"%s\".\"%s\"",
                            seqName, colName, schema, tableName
                        );
                        jdbc.execute(syncSql);
                        log.info("Synchronized Postgres sequence {} to max value of column {}", seqName, colName);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Could not synchronize Postgres sequences for table {}: {}", tableName, e.getMessage());
        }
    }
}