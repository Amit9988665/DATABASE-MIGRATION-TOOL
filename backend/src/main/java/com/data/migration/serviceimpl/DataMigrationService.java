package com.data.migration.serviceimpl;

import com.data.migration.model.DatabaseMetadata;
import com.data.migration.model.TableColumnSelection;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

public interface DataMigrationService {

    void migrateData(
            JdbcTemplate sourceJdbc,
            JdbcTemplate clickHouseJdbc,
            String databaseName,
            DatabaseMetadata metadata,
            boolean incrementalMode
    );

    void migrateData(
            JdbcTemplate sourceJdbc,
            JdbcTemplate clickHouseJdbc,
            String databaseName,
            DatabaseMetadata metadata,
            boolean incrementalMode,
            List<TableColumnSelection> columnSelections
    );
}