package com.database.engine.expression.conditions;

import com.database.engine.expression.Condition;
import com.database.engine.model.Row;

public class SqlLikeCondition implements Condition {

    private final int columnIndex;
    private final String regex;

    public SqlLikeCondition(int columnIndex, String sqlLikePattern) {
        this.columnIndex = columnIndex;
        this.regex = convertSqlLikeToRegex(sqlLikePattern);
    }

    @Override
    public boolean matches(Row row) {
        String value = row.get(columnIndex);
        if (value == null) return false;
        return value.matches(regex);
    }

    private String convertSqlLikeToRegex(String pattern) {
        String escaped = pattern
                .replace(".", "\\.")
                .replace("?", "\\?")
                .replace("+", "\\+")
                .replace("*", "\\*")
                .replace("^", "\\^")
                .replace("$", "\\$")
                .replace("(", "\\(")
                .replace(")", "\\)")
                .replace("[", "\\[")
                .replace("]", "\\]")
                .replace("{", "\\{")
                .replace("}", "\\}")
                .replace("|", "\\|");

        escaped = escaped.replace("%", ".*").replace("_", ".");

        return "^" + escaped + "$";
    }
}