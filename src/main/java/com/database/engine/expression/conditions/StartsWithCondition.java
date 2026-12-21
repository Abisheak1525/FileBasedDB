package com.database.engine.expression.conditions;

import com.database.engine.expression.Condition;
import com.database.engine.model.Row;

public class StartsWithCondition implements Condition {

    private final int columnIndex;
    private final String value;

    public StartsWithCondition(int columnIndex, String value) {
        this.columnIndex = columnIndex;
        this.value = value;
    }

    @Override
    public boolean matches(Row row) {
        String v = row.get(columnIndex);
        return v != null && v.startsWith(value);
    }
}