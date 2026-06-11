package com.data.migration.util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class BatchInsertUtil {

    private BatchInsertUtil() {
    }

    public static List<List<Map<String, Object>>> split(
            List<Map<String, Object>> rows,
            int batchSize) {

        List<List<Map<String, Object>>> batches =
                new ArrayList<>();

        for (int i = 0; i < rows.size(); i += batchSize) {

            batches.add(
                    rows.subList(
                            i,
                            Math.min(
                                    i + batchSize,
                                    rows.size()
                            )
                    )
            );
        }

        return batches;
    }
}