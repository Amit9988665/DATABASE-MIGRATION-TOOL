package com.data.migration.mapper;

import com.data.migration.metadata.MetadataExtractor;
import com.data.migration.metadata.MysqlMetadataExtractor;
import com.data.migration.metadata.PostgresMetadataExtractor;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MetadataExtractorFactory {

    private final PostgresMetadataExtractor postgres;

    private final MysqlMetadataExtractor mysql;

    public MetadataExtractor get(
            String dbType) {

        return switch (dbType.toUpperCase()) {

            case "POSTGRESQL" -> postgres;

            case "MYSQL" -> mysql;

            default ->
                    throw new RuntimeException(
                            "Unsupported DB : "
                                    + dbType
                    );
        };
    }
}