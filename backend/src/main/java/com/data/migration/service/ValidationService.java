package com.data.migration.service;

import com.data.migration.model.MigrationRequest;

public interface ValidationService {

    void validate(MigrationRequest request);
}