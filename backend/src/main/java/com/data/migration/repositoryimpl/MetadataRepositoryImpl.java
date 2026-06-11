package com.data.migration.repositoryimpl;

import com.data.migration.metadata.PostgresMetadataExtractor;
import com.data.migration.model.DatabaseMetadata;
import com.data.migration.repository.MetadataRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
@RequiredArgsConstructor
public class MetadataRepositoryImpl
        implements MetadataRepository {

    private final PostgresMetadataExtractor metadataExtractor;

    @Override
    public DatabaseMetadata getMetadata(
            JdbcTemplate jdbc,
            String schemaName, List<String> tableNames) {

        return metadataExtractor.extract(
                jdbc,
                schemaName,tableNames
        );
    }
}