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
                        "Invalid WHERE filter: " + f, e);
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

    private static Condition buildSingle(FilterDTO f, Database db, List<String> schema) {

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
                db.queries().greaterThan(col, Integer.parseInt(val), schema);

            case LT ->
                db.queries().lessThan(col, Integer.parseInt(val), schema);

            case GTE ->
                db.queries().greaterThanEquals(col, Integer.parseInt(val), schema);
            
            case LTE ->
                db.queries().lessThanEquals(col, Integer.parseInt(val), schema);
            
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
