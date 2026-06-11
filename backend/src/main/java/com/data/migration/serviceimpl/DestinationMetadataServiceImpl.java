package com.data.migration.serviceimpl;

import com.data.migration.config.ClickHouseJdbcFactory;
import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.service.DestinationMetadataService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DestinationMetadataServiceImpl
        implements DestinationMetadataService {

    private final ClickHouseJdbcFactory clickHouseJdbcFactory;

    @Override
    public List<String> getDatabases(
            DatabaseConnectionDTO request) {

        JdbcTemplate jdbc =
                clickHouseJdbcFactory.create(
                        request
                );

        return jdbc.queryForList(
                "SHOW DATABASES",
                String.class
        );
    }

    @Override
    public List<String> getTables(
            DatabaseConnectionDTO request) {

        JdbcTemplate jdbc =
                clickHouseJdbcFactory.create(
                        request
                );

        return jdbc.queryForList(
                """
                SELECT name
                FROM system.tables
                WHERE database = ?
                ORDER BY name
                """,
                String.class,
                request.getDatabase()
        );
    }
}