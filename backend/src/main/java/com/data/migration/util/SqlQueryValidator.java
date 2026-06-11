package com.data.migration.util;

import com.data.migration.exception.MigrationException;

import java.util.Set;
import java.util.regex.Pattern;

public final class SqlQueryValidator {

    private static final int MAX_QUERY_LENGTH = 10_000;

    private static final Pattern SELECT_START =
            Pattern.compile("^\\s*SELECT\\b", Pattern.CASE_INSENSITIVE | Pattern.DOTALL);

    private static final Set<String> FORBIDDEN_KEYWORDS = Set.of(
            "INSERT", "UPDATE", "DELETE", "DROP", "ALTER", "CREATE",
            "TRUNCATE", "EXEC", "EXECUTE", "MERGE", "GRANT", "REVOKE",
            "CALL", "REPLACE", "RENAME", "ATTACH", "DETACH", "KILL",
            "SHUTDOWN", "LOAD", "OUTFILE", "INFILE", "COPY"
    );

    private SqlQueryValidator() {
    }

    public static String validateSelectQuery(String sql) {

        if (sql == null || sql.isBlank()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "SQL query is required"
            );
        }

        String trimmed = sql.trim();

        if (trimmed.length() > MAX_QUERY_LENGTH) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "SQL query exceeds maximum length of "
                            + MAX_QUERY_LENGTH
                            + " characters"
            );
        }

        if (!SELECT_START.matcher(trimmed).find()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Only SELECT queries are allowed"
            );
        }

        if (containsMultipleStatements(trimmed)) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Multiple SQL statements are not allowed"
            );
        }

        String upper = trimmed.toUpperCase();

        for (String keyword : FORBIDDEN_KEYWORDS) {
            if (containsKeyword(upper, keyword)) {
                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "Forbidden keyword detected in query: " + keyword
                );
            }
        }

        return trimmed;
    }

    private static boolean containsMultipleStatements(String sql) {

        String withoutTrailing =
                sql.endsWith(";")
                        ? sql.substring(0, sql.length() - 1).trim()
                        : sql;

        return withoutTrailing.contains(";");
    }

    private static boolean containsKeyword(
            String upperSql,
            String keyword) {

        Pattern pattern =
                Pattern.compile(
                        "\\b" + keyword + "\\b",
                        Pattern.CASE_INSENSITIVE
                );

        return pattern.matcher(upperSql).find();
    }
}
