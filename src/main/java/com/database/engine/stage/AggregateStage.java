package com.database.engine.stage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.database.engine.expression.AggregateSpec;
import com.database.engine.model.ColumnResolver;
import com.database.engine.model.GroupKey;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;
import com.database.engine.service.AggregateService;

public class AggregateStage implements QueryStage {

    private final List<AggregateSpec> specs;
    private final AggregateService agg = new AggregateService();

    public AggregateStage(List<AggregateSpec> specs) {
        this.specs = specs;
    }

    @Override
    public QueryContext apply(QueryContext input) {

        if (specs == null || specs.isEmpty()) {
            return input;
        }

        if (input.isGrouped()) {

            List<Row> resultRows = new ArrayList<>();
            List<String> resultSchema = new ArrayList<>();
            resultSchema.addAll(input.groupByColumns);

            for (AggregateSpec spec : specs) {
                resultSchema.add(spec.getOutputColumnName());
            }

            for (Map.Entry<GroupKey, List<Row>> entry : input.groupedRows.entrySet()) {

                GroupKey key = entry.getKey();
                List<Row> rows = entry.getValue();

                List<String> rowValues = new ArrayList<>(key.values());

                for (AggregateSpec spec : specs) {
                    rowValues.add(evaluateAggregate(spec, rows, input.baseSchema));
                }

                resultRows.add(new Row(rowValues));
            }
            // System.out.println("RESULT SCHEMA = " + resultSchema);
            // System.out.println("FIRST ROW = " + resultRows.get(0).getValues());

            return new QueryContext(resultRows, resultSchema);
        }

        List<Row> resultRows = new ArrayList<>();
        List<String> resultSchema = new ArrayList<>();

        for (AggregateSpec spec : specs) {
            resultSchema.add(spec.getOutputColumnName());
        }

        List<String> values = new ArrayList<>();

        for (AggregateSpec spec : specs) {
            values.add(evaluateAggregate(spec, input.rows, input.baseSchema));
        }

        resultRows.add(new Row(values));

        return new QueryContext(resultRows, resultSchema);
    }

    private String evaluateAggregate( AggregateSpec spec, List<Row> rows, List<String> schema) {

        return switch (spec.type) {

            case COUNT ->
                String.valueOf(agg.count(rows));

            case SUM -> {
                int idx = ColumnResolver.resolve(schema, spec.column);
                yield String.valueOf(agg.sum(rows, idx));
            }

            case AVG -> {
                int idx = ColumnResolver.resolve(schema, spec.column);
                yield String.valueOf(agg.avg(rows, idx));
            }

            case MIN -> {
                int idx = ColumnResolver.resolve(schema, spec.column);
                yield String.valueOf(agg.min(rows, idx));
            }

            case MAX -> {
                int idx = ColumnResolver.resolve(schema, spec.column);
                yield String.valueOf(agg.max(rows, idx));
            }
        };
    }
}