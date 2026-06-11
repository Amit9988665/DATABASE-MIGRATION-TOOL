package com.data.migration.service;

import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.SourceRequest;

public interface ConnectionTestService {

    boolean testPostgresConnection(
            DatabaseConnectionDTO connection
    );

    boolean testMysqlConnection(
            DatabaseConnectionDTO connection
    );

    boolean testClickHouseConnection(
            DatabaseConnectionDTO connection
    );

    boolean testSourceConnection(
            SourceRequest connection
    );

    boolean testDestinationConnection(
            DatabaseConnectionDTO connection
    );
}