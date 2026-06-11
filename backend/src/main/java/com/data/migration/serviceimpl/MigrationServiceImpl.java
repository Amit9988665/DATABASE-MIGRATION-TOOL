package com.data.migration.serviceimpl;

import com.data.migration.config.JdbcTemplateFactory;
import com.data.migration.model.DatabaseMetadata;
import com.data.migration.model.MigrationRequest;
import com.data.migration.repository.ClickHouseRepository;
import com.data.migration.repository.MetadataRepository;
import com.data.migration.service.DataMigrationService;
import com.data.migration.service.MigrationService;
import com.data.migration.service.SchemaMigrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MigrationServiceImpl
        implements MigrationService {

    private final JdbcTemplateFactory jdbcTemplateFactory;

    private final MetadataRepository metadataRepository;

    private final ClickHouseRepository clickHouseRepository;

    private final SchemaMigrationService schemaMigrationService;

    private final DataMigrationService dataMigrationService;

    @Override
    public void migrate(MigrationRequest request) {

        JdbcTemplate sourceJdbc =
                jdbcTemplateFactory.create(
                        request.getSource(),
                        request.getSourceDbType().name()
                );

        JdbcTemplate clickHouseJdbc =
                jdbcTemplateFactory.create(
                        request.getDestination(),
                        request.getDestinationDbType().name()
                );

        String schemaName =
                request.getSchemaName() == null ||
                        request.getSchemaName().isBlank()
                        ? request.getSource().getDatabase()
                        : request.getSchemaName();



        // Read source metadata
        DatabaseMetadata metadata =
                metadataRepository.getMetadata(
                        sourceJdbc,
                        schemaName,
                        request.getTableNames()
                );

        // Create ClickHouse database
        if (request.isMigrateSchema()) {

//            clickHouseRepository.createDatabase(
//                    clickHouseJdbc,
//                    request.getDestination().getDatabase()
//            );

            // Create tables
            schemaMigrationService.migrateSchema(
                    clickHouseJdbc,
                    request.getSourceDbType().name(),
                    request.getDestinationDbType().name(),
                    request.getDestination().getDatabase(),
                    metadata
            );
        }

        // Migrate data
        if (request.isMigrateData()) {

            dataMigrationService.migrateData(
                    sourceJdbc,
                    clickHouseJdbc,
                    request.getDestination().getDatabase(),
                    metadata,
                    request.isIncrementalMode(),
                    request.getColumnSelections()
            );
        }
    }
}