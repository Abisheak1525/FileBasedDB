package com.database.engine.expression;

import com.database.engine.model.Row;

/**
 * Base class for numeric comparisons. Empty or non-numeric values never
 * match (like SQL NULL) instead of throwing.
 */
public abstract class NumericCondition implements Condition {

    protected final int columnIndex;
    protected final double value;

    protected NumericCondition(int columnIndex, double value) {
        this.columnIndex = columnIndex;
        this.value = value;
    }

    /** The row's value as a number, or NaN when empty or not numeric. */
    protected double getRowValue(Row row) {
        String raw = row.get(columnIndex);
        if (raw == null || raw.isBlank()) {
            return Double.NaN;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
