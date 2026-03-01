package com.database.engine.expression;

import com.database.engine.expression.conditions.AndCondition;
import com.database.engine.expression.conditions.OrCondition;

public class ConditionFactory {
    public static Condition and(Condition c1, Condition c2) {
        return new AndCondition(c1, c2);
    }

    public static Condition or(Condition c1, Condition c2) {
        return new OrCondition(c1, c2);
    }
}
