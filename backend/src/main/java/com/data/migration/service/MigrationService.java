package com.data.migration.service;

import com.data.migration.model.MigrationRequest;

public interface MigrationService {

    void migrate(
            MigrationRequest request
    );
}