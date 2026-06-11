package com.data.migration.util;

public final class MigrationConstants {

    private MigrationConstants() {
    }

    public static final int DEFAULT_BATCH_SIZE = 10000;

    public static final int MAX_BATCH_SIZE = 10000;

    public static final String CLICKHOUSE_ENGINE =
            "MergeTree()";

    public static final String DEFAULT_ORDER_BY =
            "tuple()";

    public static final String PUBLIC_SCHEMA =
            "public";
}