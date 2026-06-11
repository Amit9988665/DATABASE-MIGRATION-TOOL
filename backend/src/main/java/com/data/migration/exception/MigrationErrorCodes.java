package com.data.migration.exception;

public final class MigrationErrorCodes {

    private MigrationErrorCodes() {
    }

    public static final String CONNECTION_FAILED =
            "CONNECTION_FAILED";

    public static final String METADATA_FETCH_FAILED =
            "METADATA_FETCH_FAILED";

    public static final String TABLE_CREATION_FAILED =
            "TABLE_CREATION_FAILED";

    public static final String DATA_MIGRATION_FAILED =
            "DATA_MIGRATION_FAILED";

    public static final String INVALID_CONFIGURATION =
            "INVALID_CONFIGURATION";
}