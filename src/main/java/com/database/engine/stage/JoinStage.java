package com.database.engine.stage;

import java.util.ArrayList;
import java.util.List;

import com.database.engine.expression.JoinSpec;
import com.database.engine.model.QueryContext;
import com.database.engine.service.JoinService;

public class JoinStage implements QueryStage {

    private final List<JoinSpec> joins = new ArrayList<>();
    private final JoinService joinService = new JoinService();

    public JoinStage addJoin(JoinSpec spec) {
        joins.add(spec);
        return this;
    }

    @Override
    public QueryContext apply(QueryContext input) {

        QueryContext current = input;

        if (joins.isEmpty()) {
            return current;
        }

        for (JoinSpec spec : joins) {
            current = joinService.join(spec.joinType, current, spec.rightRows, spec.rightSchema, spec.condition, spec.tableName);
        }

        return current;
    }
}
