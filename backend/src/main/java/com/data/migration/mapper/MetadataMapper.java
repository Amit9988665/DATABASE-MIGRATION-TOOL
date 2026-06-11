package com.data.migration.mapper;

import com.data.migration.model.ColumnMetadata;
import com.data.migration.model.TableMetadata;

public final class MetadataMapper {

    private MetadataMapper() {
    }

    public static void enrich(
            TableMetadata table) {

        for (ColumnMetadata column :
                table.getColumns()) {

            column.setClickHouseType(
                    PostgresToClickHouseTypeMapper.map(
                            column.getPostgresType(),
                            column.isNullable()
                    )
            );
        }
    }
}