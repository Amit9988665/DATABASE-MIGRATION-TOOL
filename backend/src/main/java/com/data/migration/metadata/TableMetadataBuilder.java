package com.data.migration.metadata;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.TableMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class TableMetadataBuilder {

    private final ColumnMetadataBuilder columnBuilder;

    public TableMetadata build(
            JdbcTemplate jdbc,
            String schemaName,
            String tableName) {

        TableMetadata table =
                new TableMetadata();

        table.setSchemaName(schemaName);
        table.setTableName(tableName);

        List<ColumnMetadata> columns =
                columnBuilder.buildColumns(
                        jdbc,
                        schemaName,
                        tableName
                );

        table.setColumns(columns);

        return table;
    }
}