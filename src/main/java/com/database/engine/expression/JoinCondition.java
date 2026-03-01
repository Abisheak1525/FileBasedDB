package com.database.engine.expression;

import com.database.engine.model.Row;

public interface JoinCondition {
    boolean matches(Row left, Row right);
}
    