package com.database.engine.expression.conditions;

import com.database.engine.expression.NumericCondition;
import com.database.engine.model.Row;


public class NumericGreaterThanOrEqualsCondition extends NumericCondition {

    public NumericGreaterThanOrEqualsCondition(int columnIndex, double value) {
        super(columnIndex, value);
    }

    @Override
    public boolean matches(Row row) {
        return getRowValue(row) >= value;
    }

}
