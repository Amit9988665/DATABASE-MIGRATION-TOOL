package com.data.migration.metadata;

import com.data.migration.model.DatabaseMetadata;
import com.data.migration.model.TableMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@RequiredArgsConstructor
public class MysqlMetadataExtractor
        implements MetadataExtractor {

    private final TableMetadataBuilder tableBuilder;

    @Override
    public DatabaseMetadata extract(
            JdbcTemplate jdbc,
            String schemaName,
            List<String> tableNames) {

        List<String> tables;

        if (tableNames != null
                && !tableNames.isEmpty()) {

            tables = tableNames;

        } else {

            tables =
                    jdbc.queryForList(
                            """
                            SELECT table_name
                            FROM information_schema.tables
                            WHERE table_schema = ?
                            AND table_type = 'BASE TABLE'
                            ORDER BY table_name
                            """,
                            String.class,
                            schemaName
                    );
        }

        DatabaseMetadata metadata =
                new DatabaseMetadata();

        metadata.setSchemaName(schemaName);

        metadata.setTables(
                tables.stream()
                        .map(table ->
                                tableBuilder.build(
                                        jdbc,
                                        schemaName,
                                        table
                                ))
                        .toList()
        );

        metadata.setTotalTables(
                metadata.getTables().size()
        );

        return metadata;
    }
}