package com.database.engine.expression;

import com.database.engine.model.Row;

public abstract class NumericCondition implements Condition {

    protected final int columnIndex;
    protected final double value;

    protected NumericCondition(int columnIndex, double value) {
        this.columnIndex = columnIndex;
        this.value = value;
    }

    protected double getRowValue(Row row) {
        return Double.parseDouble(row.get(columnIndex));
    }
}
