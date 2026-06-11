package com.data.migration.model;

import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.TableColumnSelection;
import lombok.Data;

import java.util.List;

@Data
public class MigrationRequest {

    private DatabaseConnectionDTO source;

    private DatabaseConnectionDTO destination;

    private DatabaseType sourceDbType;

    private DatabaseType destinationDbType;

    private boolean migrateSchema = true;

    private boolean migrateData = true;

    private String schemaName;

    private List<String> tableNames;

    private boolean incrementalMode = false;

    private List<TableColumnSelection> columnSelections;

}