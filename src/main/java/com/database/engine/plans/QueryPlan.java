package com.database.engine.plans;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.database.engine.model.Database;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Table;
import com.database.engine.stage.QueryStage;

public class QueryPlan {

    private final List<QueryStage> stages = new ArrayList<>();
    private String baseTable;

    public QueryPlan from(String table) {
        this.baseTable = table;
        return this;
    }

    public QueryPlan addStage(QueryStage stage) {
        if (stage != null) {
            stages.add(stage);
        }
        return this;
    }

    public QueryContext execute(Database db) throws IOException {

        Table table = db.getTable(baseTable);

        QueryContext context = new QueryContext(
            table.selectAll(),
            QueryContext.AddUniqueSchema(
                db.getColumns(baseTable),
                baseTable
            )
        );

        for (QueryStage stage : stages) {
            context = stage.apply(context);
        }

        return context;
    }
}