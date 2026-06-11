package com.data.migration.util;

import com.data.migration.exception.MigrationException;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SqlUnionValidator {

    private static final Pattern UNION_SPLIT =
            Pattern.compile(
                    "\\bUNION\\s+ALL\\b|\\bUNION\\b",
                    Pattern.CASE_INSENSITIVE
            );

    private SqlUnionValidator() {
    }

    public static void validateUnionQuery(String sql) {

        if (sql == null || !sql.toUpperCase().contains("UNION")) {
            return;
        }

        String[] parts = UNION_SPLIT.split(sql);
        List<Integer> columnCounts = new ArrayList<>();

        for (String part : parts) {
            columnCounts.add(countSelectColumns(part));
        }

        int expected = columnCounts.get(0);

        for (int i = 1; i < columnCounts.size(); i++) {

            if (!columnCounts.get(i).equals(expected)) {

                throw new MigrationException(
                        "VALIDATION_ERROR",
                        "UNION queries must return the same number of columns. "
                                + "First SELECT has "
                                + expected
                                + " column(s), but part "
                                + (i + 1)
                                + " has "
                                + columnCounts.get(i)
                                + " column(s). "
                                + "Use the Visual Query Builder to align columns."
                );
            }
        }

        if (expected == 0) {
            throw new MigrationException(
                    "VALIDATION_ERROR",
                    "Could not parse SELECT columns in UNION query"
            );
        }
    }

    private static int countSelectColumns(String selectPart) {

        Matcher selectMatcher =
                Pattern.compile(
                        "\\bSELECT\\b",
                        Pattern.CASE_INSENSITIVE
                ).matcher(selectPart);

        if (!selectMatcher.find()) {
            return 0;
        }

        int start = selectMatcher.end();
        int fromIndex = findTopLevelFrom(selectPart, start);

        if (fromIndex < 0) {
            return 0;
        }

        String projection =
                selectPart.substring(start, fromIndex).trim();

        if (projection.isEmpty()) {
            return 0;
        }

        if ("*".equals(projection)) {
            return 1;
        }

        return splitTopLevel(projection, ',').size();
    }

    private static int findTopLevelFrom(
            String sql,
            int start) {

        int depth = 0;

        for (int i = start; i < sql.length() - 3; i++) {

            char ch = sql.charAt(i);

            if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
            } else if (depth == 0
                    && sql.regionMatches(true, i, "FROM", 0, 4)) {

                char before = i == 0 ? ' ' : sql.charAt(i - 1);
                char after = i + 4 >= sql.length()
                        ? ' '
                        : sql.charAt(i + 4);

                if (!Character.isLetterOrDigit(before)
                        && !Character.isLetterOrDigit(after)) {

                    return i;
                }
            }
        }

        return -1;
    }

    private static List<String> splitTopLevel(
            String input,
            char delimiter) {

        List<String> parts = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        int depth = 0;

        for (char ch : input.toCharArray()) {

            if (ch == '(') {
                depth++;
            } else if (ch == ')') {
                depth--;
            }

            if (ch == delimiter && depth == 0) {
                parts.add(current.toString().trim());
                current.setLength(0);
            } else {
                current.append(ch);
            }
        }

        if (!current.isEmpty()) {
            parts.add(current.toString().trim());
        }

        return parts;
    }
}
