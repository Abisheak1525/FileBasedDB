package com.database.engine.stage;
import com.database.engine.model.QueryContext;

public interface QueryStage {
    QueryContext apply(QueryContext input);
}