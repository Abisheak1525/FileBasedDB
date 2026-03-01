package com.database.engine.stage;
import java.util.ArrayList;
import java.util.List;

import com.database.engine.expression.Condition;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;

public class WhereStage implements QueryStage {

    private final Condition condition;

    public WhereStage(Condition condition) {
        this.condition = condition;
    }

    @Override
    public QueryContext apply(QueryContext input) {

        if (condition == null) {
            return input;
        }

        List<Row> filtered = new ArrayList<>();

        for (Row row : input.rows) {
            if (condition.matches(row)) {
                filtered.add(row);
            }
        }
        
        return new QueryContext(filtered, input.schema);
    }
}
