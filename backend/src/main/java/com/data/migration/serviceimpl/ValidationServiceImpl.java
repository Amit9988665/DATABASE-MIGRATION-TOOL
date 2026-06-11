package com.data.migration.serviceimpl;

import com.data.migration.exception.MigrationException;
import com.data.migration.model.DatabaseConnectionDTO;
import com.data.migration.model.MigrationRequest;
import com.data.migration.service.ValidationService;
import org.springframework.stereotype.Service;

@Service
public class ValidationServiceImpl
        implements ValidationService {

    @Override
    public void validate(
            MigrationRequest request) {

        if (request == null) {
            throw new MigrationException(
                    "Migration request cannot be null");
        }

        validateConnection(
                request.getSource(),
                "Source"
        );

        validateConnection(
                request.getDestination(),
                "Destination"
        );
    }

    private void validateConnection(
            DatabaseConnectionDTO db,
            String type) {

        if (db == null) {
            throw new MigrationException(
                    type + " connection is required"
            );
        }

        if (db.getHost() == null
                || db.getHost().isBlank()) {

            throw new MigrationException(
                    type + " host is required"
            );
        }

        if (db.getDatabase() == null
                || db.getDatabase().isBlank()) {

            throw new MigrationException(
                    type + " database is required"
            );
        }
    }
}