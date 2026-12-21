package com.database.engine.expression.conditions;

import com.database.engine.expression.Condition;
import com.database.engine.model.Row;

public class EqualsCondition implements Condition{

    private final int colIndex;
    private final String expectedValue;

    public EqualsCondition(int columnIndex, String expectedValue) {
        this.colIndex = columnIndex;
        this.expectedValue = expectedValue;
    }

    @Override
    public boolean matches(Row row){
        String v = row.get(colIndex);
        return v != null && v.equals(expectedValue);
    }
}
