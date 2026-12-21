package com.database.engine.expression.conditions;

import com.database.engine.expression.Condition;
import com.database.engine.model.Row;

public class ContainsCondition implements Condition{
    private final int columnIndex;
    private final String expectedValue;

    public ContainsCondition(int columnIndex, String expectedValue) {
        this.columnIndex = columnIndex;
        this.expectedValue = expectedValue;
    }

    @Override
    public boolean matches(Row row) {
        String v = row.get(columnIndex);
        return v != null && v.contains(expectedValue);
    }
    
}
