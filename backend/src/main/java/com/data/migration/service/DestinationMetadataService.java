package com.data.migration.service;

import com.data.migration.model.DatabaseConnectionDTO;

import java.util.List;

public interface DestinationMetadataService {

    List<String> getDatabases(
            DatabaseConnectionDTO request
    );

    List<String> getTables(
            DatabaseConnectionDTO request
    );
}