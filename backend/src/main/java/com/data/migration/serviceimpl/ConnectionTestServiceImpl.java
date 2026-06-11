package com.data.migration.serviceimpl;

import com.data.migration.config.ClickHouseJdbcFactory;
import com.data.migration.config.JdbcTemplateFactory;
import com.data.migration.config.PostgresJdbcFactory;
import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.DatabaseType;
import com.data.migration.model.SourceRequest;
import com.data.migration.service.ConnectionTestService;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ConnectionTestServiceImpl
        implements ConnectionTestService {

    private final PostgresJdbcFactory postgresFactory;
    private final ClickHouseJdbcFactory clickHouseFactory;
    private final JdbcTemplateFactory jdbcTemplateFactory;

    @Override
    public boolean testPostgresConnection(
            DatabaseConnectionDTO connection) {

        try {

            JdbcTemplate jdbc =
                    postgresFactory.create(connection);

            jdbc.queryForObject(
                    "SELECT 1",
                    Integer.class
            );

            return true;

        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public boolean testMysqlConnection(
            DatabaseConnectionDTO connection) {

        try {

            JdbcTemplate jdbc =
                    jdbcTemplateFactory.create(
                            connection,
                            "MYSQL"
                    );

            jdbc.queryForObject(
                    "SELECT 1",
                    Integer.class
            );

            return true;

        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public boolean testClickHouseConnection(
            DatabaseConnectionDTO connection) {

        try {

            JdbcTemplate jdbc =
                    clickHouseFactory.create(connection);

            jdbc.queryForObject(
                    "SELECT 1",
                    Integer.class
            );

            return true;

        } catch (Exception ex) {
            return false;
        }
    }

    @Override
    public boolean testSourceConnection(
            SourceRequest connection) {

        if (connection == null) {
            return false;
        }

        if (connection.getDbType() == DatabaseType.MYSQL) {
            return testMysqlConnection(connection);
        }

        return testPostgresConnection(connection);
    }

    @Override
    public boolean testDestinationConnection(
            DatabaseConnectionDTO connection) {

        if (connection == null) {
            return false;
        }

        if (connection.getDbType() == DatabaseType.POSTGRESQL) {
            return testPostgresConnection(connection);
        } else if (connection.getDbType() == DatabaseType.MYSQL) {
            return testMysqlConnection(connection);
        }

        return testClickHouseConnection(connection);
    }
}