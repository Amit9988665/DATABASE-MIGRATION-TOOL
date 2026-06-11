package com.data.migration.util;

import com.data.migration.exception.MigrationException;

import java.util.regex.Pattern;

public final class SqlIdentifierValidator {

    private static final Pattern IDENTIFIER_PATTERN =
            Pattern.compile("^[a-zA-Z_][a-zA-Z0-9_]{0,127}$");

    private SqlIdentifierValidator() {
    }

    public static String validate(String identifier, String fieldName) {

        if (identifier == null || identifier.isBlank()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    fieldName + " is required"
            );
        }

        String trimmed = identifier.trim();

        if (!IDENTIFIER_PATTERN.matcher(trimmed).matches()) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    fieldName + " contains invalid characters. "
                            + "Use letters, numbers, and underscores only."
            );
        }

        return trimmed;
    }
}
