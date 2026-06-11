package com.data.migration.metadata;

import com.data.migration.model.ColumnMetadata;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class ColumnMetadataBuilder {

    public List<ColumnMetadata> buildColumns(
            JdbcTemplate jdbc,
            String schema,
            String tableName) {

        List<Map<String, Object>> rows =
                jdbc.queryForList(
                        """
                        SELECT
                            column_name,
                            data_type,
                            is_nullable,
                            character_maximum_length,
                            numeric_precision,
                            numeric_scale,
                            column_default
                        FROM information_schema.columns
                        WHERE table_schema=?
                        AND table_name=?
                        ORDER BY ordinal_position
                        """,
                        schema,
                        tableName
                );

        List<ColumnMetadata> columns =
                new ArrayList<>();

        for (Map<String, Object> row : rows) {

            ColumnMetadata column =
                    new ColumnMetadata();

            column.setColumnName(
                    String.valueOf(
                            row.get("column_name")
                    )
            );

            column.setPostgresType(
                    String.valueOf(
                            row.get("data_type")
                    )
            );

            column.setNullable(
                    "YES".equalsIgnoreCase(
                            String.valueOf(
                                    row.get("is_nullable")
                            )
                    )
            );

            if (row.get("character_maximum_length") != null) {
                column.setLength(
                        ((Number) row.get(
                                "character_maximum_length"
                        )).intValue()
                );
            }

            if (row.get("numeric_precision") != null) {
                column.setPrecision(
                        ((Number) row.get(
                                "numeric_precision"
                        )).intValue()
                );
            }

            if (row.get("numeric_scale") != null) {
                column.setScale(
                        ((Number) row.get(
                                "numeric_scale"
                        )).intValue()
                );
            }

            if (row.get("column_default") != null) {
                column.setDefaultValue(
                        row.get("column_default")
                                .toString()
                );
            }

            columns.add(column);
        }

        return columns;
    }
}