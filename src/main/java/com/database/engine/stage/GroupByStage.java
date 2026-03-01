package com.database.engine.stage;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.database.engine.model.ColumnResolver;
import com.database.engine.model.GroupKey;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;

public class GroupByStage implements QueryStage {

    private final List<String> columns;

    public GroupByStage(List<String> columns) {
        this.columns = columns;
    }

    @Override
    public QueryContext apply(QueryContext input) {

        if (columns == null) {
            return input;
        }

        Map<GroupKey, List<Row>> grouped = new LinkedHashMap<>();

        List<Integer> indices = new ArrayList<>();
        for (String col : columns) {
            indices.add(ColumnResolver.resolve(input.schema, col));
        }

        for (Row row : input.rows) {

            List<String> keyValues = new ArrayList<>();
            for (int idx : indices) {
                keyValues.add(row.get(idx));
            }

            GroupKey key = new GroupKey(keyValues);

            grouped.computeIfAbsent(key, k -> new ArrayList<>()).add(row);
        }

        List<String> newSchema = new ArrayList<>(columns);

        return new QueryContext(grouped, newSchema, columns, input.schema);
    }
}
