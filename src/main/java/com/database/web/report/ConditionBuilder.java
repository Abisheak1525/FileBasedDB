package com.database.web.report;

import java.util.List;

import com.database.engine.expression.Condition;
import com.database.engine.model.Database;
import com.database.web.report.model.FilterScope;
import com.database.web.report.model.dto.FilterDTO;

public class ConditionBuilder {

    public static Condition fromFilters(List<FilterDTO> filters, Database db, List<String> schema) {

        if (filters == null || filters.isEmpty()) {
            return null;
        }

        Condition result = null;

        for (FilterDTO f : filters) {

            Condition current;

            try {
                current = buildSingle(f, db, schema);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException(
                        "Invalid " + f.getScope() + " filter on " + f.getColumn() + ": " + e.getMessage(), e);
            }

            if (current == null)
                continue;

            if (result == null) {
                result = current;
            } else {
                result = db.queries().and(result, current);
            }
        }

        return result;
    }

    private static double number(String col, String val) {
        try {
            return Double.parseDouble(val == null ? "" : val.trim());
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Filter on " + col + " needs a number, got: " + val);
        }
    }

    private static Condition buildSingle(FilterDTO f, Database db, List<String> schema) {

        if (f.getColumn() == null || f.getOperator() == null) {
            throw new IllegalArgumentException("Each filter needs a column and an operator");
        }

        if (f.getScope() == FilterScope.HAVING &&
                !schema.contains(f.getColumn())) {

            throw new IllegalArgumentException(
                    "Invalid HAVING column: " + f.getColumn());
        }

        String col = f.getColumn();
        String val = f.getValue();

        return switch (f.getOperator()) {

            case EQ ->
                db.queries().equals(col, val, schema);

            case LIKE ->
                db.queries().like(col, val, schema);

            case GT ->
                db.queries().greaterThan(col, number(col, val), schema);

            case LT ->
                db.queries().lessThan(col, number(col, val), schema);

            case GTE ->
                db.queries().greaterThanEquals(col, number(col, val), schema);
            
            case LTE ->
                db.queries().lessThanEquals(col, number(col, val), schema);
            
            case SW ->
                db.queries().startsWith(col, val, schema);
            
            case EW ->
                db.queries().endsWith(col, val, schema);
            
            case CN ->
                db.queries().contains(col, val, schema);

            default -> throw new IllegalArgumentException("Unexpected value: " + f.getOperator());
        };
    }
}
