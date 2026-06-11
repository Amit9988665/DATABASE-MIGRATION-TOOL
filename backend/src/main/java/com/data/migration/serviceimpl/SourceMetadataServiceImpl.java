package com.data.migration.serviceimpl;

import com.data.migration.config.JdbcTemplateFactory;
import com.data.migration.metadata.ColumnMetadataBuilder;
import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.SourceRequest;
import com.data.migration.service.SourceMetadataService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SourceMetadataServiceImpl
        implements SourceMetadataService {

    private final JdbcTemplateFactory jdbcTemplateFactory;

    private final ColumnMetadataBuilder columnMetadataBuilder;

    @Override
    public List<String> getDatabases(
            SourceRequest request) {

        JdbcTemplate jdbc =
                jdbcTemplateFactory.create(
                        request,
                        request.getDbType().name()
                );

        if (request.getDbType()
                == DatabaseType.MYSQL) {

            return jdbc.queryForList(
                    "SHOW DATABASES",
                    String.class
            );
        }

        return jdbc.queryForList(
                """
                SELECT datname
                FROM pg_database
                WHERE datistemplate = false
                ORDER BY datname
                """,
                String.class
        );
    }

    @Override
    public List<String> getTables(
            SourceRequest request) {

        JdbcTemplate jdbc =
                jdbcTemplateFactory.create(
                        request,
                        request.getDbType().name()
                );

        String schemaName = request.getSchemaName() != null && !request.getSchemaName().isBlank()
                ? request.getSchemaName()
                : request.getDatabase();

        if (request.getDbType()
                == DatabaseType.MYSQL) {

            return jdbc.queryForList(
                    """
                    SELECT table_name
                    FROM information_schema.tables
                    WHERE table_schema = ?
                    ORDER BY table_name
                    """,
                    String.class,
                    schemaName
            );
        }

        return jdbc.queryForList(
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

    @Override
    public List<String> getSchemas(
            SourceRequest request) {

        if (request.getDbType()
                == DatabaseType.MYSQL) {

            return List.of(
                    request.getDatabase()
            );
        }

        JdbcTemplate jdbc =
                jdbcTemplateFactory.create(
                        request,
                        request.getDbType().name()
                );

        return jdbc.queryForList(
                """
                SELECT schema_name
                FROM information_schema.schemata
                ORDER BY schema_name
                """,
                String.class
        );
    }

    @Override
    public List<String> getSchemaTables(
            SourceRequest request) {

        JdbcTemplate jdbc =
                jdbcTemplateFactory.create(
                        request,
                        request.getDbType().name()
                );

        return jdbc.queryForList(
                """
                SELECT table_name
                FROM information_schema.tables
                WHERE table_schema = ?
                AND table_type = 'BASE TABLE'
                ORDER BY table_name
                """,
                String.class,
                request.getSchemaName()
        );
    }

    @Override
    public List<ColumnMetadata> getTableColumns(
            SourceRequest request) {

        JdbcTemplate jdbc =
                jdbcTemplateFactory.create(
                        request,
                        request.getDbType().name()
                );

        String schema = request.getSchemaName() != null
                && !request.getSchemaName().isBlank()
                ? request.getSchemaName()
                : request.getDatabase();

        return columnMetadataBuilder.buildColumns(
                jdbc,
                schema,
                request.getTableName()
        );
    }
}