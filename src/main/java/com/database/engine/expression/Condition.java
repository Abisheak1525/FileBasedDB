package com.database.engine.expression;
import com.database.engine.model.Row;
public interface  Condition {
    boolean matches(Row row);
}
