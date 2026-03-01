package com.database.engine.expression.conditions;

import com.database.engine.expression.JoinCondition;
import com.database.engine.model.Row;

public class EqualsJoinCondition implements JoinCondition {

    private final int leftColumnIndex;
    private final int rightColumnIndex;

    public EqualsJoinCondition(int leftColumnIndex, int rightColumnIndex) {
        this.leftColumnIndex = leftColumnIndex;
        this.rightColumnIndex = rightColumnIndex;
    }

    @Override
    public boolean matches(Row left, Row right) {

        String leftValue  = left.get(leftColumnIndex);
        String rightValue = right.get(rightColumnIndex);

        if (leftValue == null || rightValue == null) {
            return false;
        }

        return leftValue.equals(rightValue);
    }
}