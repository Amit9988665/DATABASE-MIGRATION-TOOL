package com.data.migration.metadata;

import com.data.migration.model.DatabaseMetadata;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

public interface MetadataExtractor {

    DatabaseMetadata extract(
            JdbcTemplate jdbc,
            String schemaName, List<String> tableNames
            );
}