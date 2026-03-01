package com.database.engine.service;

import java.util.ArrayList;
import java.util.List;

import com.database.engine.expression.JoinCondition;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;

public class JoinService {

    public QueryContext join(int type, QueryContext left, List<Row> rightRows, List<String> rightSchema, JoinCondition condition, String tableName) {

        List<Row> joinedRows = switch (type) {
            case 2 ->
                innerJoin(left.rows, rightRows, condition);
            case 3 ->
                leftJoin(left.rows, rightRows, condition);
            case 4 ->
                rightJoin(left.rows, rightRows, condition);
            case 5 ->
                fullJoin(left.rows, rightRows, condition);
            default ->
                throw new IllegalArgumentException("Invalid join type: " + type);
        };

        List<String> mergedSchema = new ArrayList<>();
        mergedSchema.addAll(left.schema);
        mergedSchema.addAll(QueryContext.AddUniqueSchema(rightSchema, tableName));

        return new QueryContext(joinedRows, mergedSchema);
    }

    public List<Row> innerJoin(List<Row> leftRow, List<Row> rightRow, JoinCondition joinCondition) {
        List<Row> result = new ArrayList<>();

        for (Row left : leftRow) {
            for (Row right : rightRow) {
                if (joinCondition.matches(left, right)) {
                    result.add(merge(left, right));
                }
            }
        }
        return result;
    }

    public List<Row> leftJoin(List<Row> leftRows, List<Row> rightRows, JoinCondition joinCondition) {
        List<Row> result = new ArrayList<>();

        Row nullRow = createNullRow(rightRows.isEmpty() ? 0 : rightRows.get(0).getValues().size());

        for (Row left : leftRows) {
            boolean matches = false;

            for (Row right : rightRows) {
                if (joinCondition.matches(left, right)) {
                    result.add(merge(left, right));
                    matches = true;
                }
            }

            if (!matches) {
                result.add(merge(left, nullRow));
            }
        }
        return result;
    }

    public List<Row> rightJoin(List<Row> leftRows, List<Row> rightRows, JoinCondition joinCondition) {
        List<Row> result = new ArrayList<>();

        Row nullRow = createNullRow(leftRows.isEmpty() ? 0 : leftRows.get(0).getValues().size());

        for (Row right : rightRows) {
            boolean matches = false;

            for (Row left : leftRows) {
                if (joinCondition.matches(left, right)) {
                    result.add(merge(left, right));
                    matches = true;
                }
            }

            if (!matches) {
                result.add(merge(nullRow, right));
            }
        }
        return result;
    }

    public List<Row> fullJoin(List<Row> leftRows, List<Row> rightRows, JoinCondition joinCondition) {

        List<Row> result = new ArrayList<>();

        Row nullLeft = createNullRow(leftRows.isEmpty() ? 0 : leftRows.get(0).getValues().size());
        Row nullRight = createNullRow(rightRows.isEmpty() ? 0 : rightRows.get(0).getValues().size());

        boolean[] rightMatched = new boolean[rightRows.size()];

        for (Row left : leftRows) {
            boolean matched = false;

            for (int i = 0; i < rightRows.size(); i++) {
                Row right = rightRows.get(i);

                if (joinCondition.matches(left, right)) {
                    result.add(merge(left, right));
                    rightMatched[i] = true;
                    matched = true;
                }
            }

            if (!matched) {
                result.add(merge(left, nullRight));
            }
        }

        for (int i = 0; i < rightRows.size(); i++) {
            if (!rightMatched[i]) {
                result.add(merge(nullLeft, rightRows.get(i)));
            }
        }

        return result;
    }

    private Row createNullRow(int columnCount) {
        List<String> values = new ArrayList<>();
        for (int i = 0; i < columnCount; i++) {
            values.add(null);
        }
        return new Row(values);
    }

    private Row merge(Row left, Row right) {

        List<String> values = new ArrayList<>();

        values.addAll(left.getValues());
        values.addAll(right.getValues());

        return new Row(values);
    }
}
