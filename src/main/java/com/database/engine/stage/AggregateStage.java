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

        if (spec.type == AggregateSpec.Type.COUNT) {
            return String.valueOf(agg.count(rows));
        }

        int idx = ColumnResolver.resolve(schema, spec.column);
        try {
            return switch (spec.type) {
                case SUM -> String.valueOf(agg.sum(rows, idx));
                case AVG -> formatNumber(agg.avg(rows, idx));
                case MIN -> formatNumber(agg.min(rows, idx));
                case MAX -> formatNumber(agg.max(rows, idx));
                default -> throw new IllegalStateException("Unexpected aggregate: " + spec.type);
            };
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException(
                    spec.type + " needs a numeric column, but " + spec.column + " has non-numeric values");
        }
    }

    /** Whole numbers without ".0"; empty when there were no values (infinite). */
    private static String formatNumber(double value) {
        if (Double.isInfinite(value) || Double.isNaN(value)) {
            return "";
        }
        if (value == Math.rint(value) && Math.abs(value) < 1e15) {
            return String.valueOf((long) value);
        }
        return String.valueOf(value);
    }
}