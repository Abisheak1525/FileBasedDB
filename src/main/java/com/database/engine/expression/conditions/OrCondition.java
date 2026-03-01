package com.database.engine.expression.conditions;

import com.database.engine.expression.Condition;
import com.database.engine.model.Row;

public class OrCondition implements Condition {

    private final Condition left;
    private final Condition right;

    public OrCondition(Condition left, Condition right) {
        this.left = left;
        this.right = right;
    }

    @Override
    public boolean matches(Row row) {
        return left.matches(row) || right.matches(row);
    }
}