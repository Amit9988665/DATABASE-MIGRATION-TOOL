package com.data.migration.repository;

import com.data.migration.model.DatabaseMetadata;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

public interface MetadataRepository {

    DatabaseMetadata getMetadata(
            JdbcTemplate jdbc,
            String schemaName,
            List<String> tableName
    );
}