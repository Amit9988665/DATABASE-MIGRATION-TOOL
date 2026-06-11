package com.data.migration.mapper;

import java.sql.Timestamp;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

public final class RowDataMapper {

    private RowDataMapper() {
    }

    public static Map<String,Object> mapRow(
            Map<String,Object> sourceRow) {

        Map<String,Object> target =
                new LinkedHashMap<>();

        sourceRow.forEach((k,v) -> {

            if (v instanceof Timestamp ts) {

                target.put(
                        k,
                        ts.toLocalDateTime()
                );

            } else if (v instanceof LocalDate date) {

                target.put(
                        k,
                        date
                );

            } else if (v instanceof LocalDateTime dt) {

                target.put(
                        k,
                        dt
                );

            } else {

                target.put(k,v);
            }
        });

        return target;
    }
}