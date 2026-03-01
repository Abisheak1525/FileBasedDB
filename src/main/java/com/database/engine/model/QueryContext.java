package com.database.engine.model;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class QueryContext {

    public final List<Row> rows;
    public final List<String> schema;
    public Map<GroupKey, List<Row>> groupedRows;
    public List<String> groupByColumns;
    public final List<String> baseSchema;

    // non-grouped
    public QueryContext(List<Row> rows, List<String> schema, String tableName) {
        this.rows = rows;
        this.schema = AddUniqueSchema(schema, tableName);
        this.baseSchema = schema;
        this.groupedRows = null;
        this.groupByColumns = null;
    }

    public QueryContext(List<Row> rows, List<String> schema) {
        this.rows = rows;
        this.schema = schema;
        this.baseSchema = schema;
        this.groupedRows = null;
        this.groupByColumns = null;
    }

    // Grouped
    public QueryContext(Map<GroupKey, List<Row>> groupedRows, List<String> schema, List<String> groupByColumns, List<String> baseSchema) {
        this.rows = null;
        this.schema = schema;
        this.baseSchema = baseSchema;
        this.groupedRows = groupedRows;
        this.groupByColumns = groupByColumns;
    }

    // Adds table name to schema for unique identifications
    public static List<String> AddUniqueSchema(List<String> schema2, String tableName) {
        List<String> result = new ArrayList<>();
        for (String sch : schema2) {
            result.add(tableName + "." + sch);
        }
        return result;
    }

    public boolean isGrouped() {
        return groupedRows != null;
    }

    public QueryContext project(List<String> selectedCols) {

        List<Integer> indices = new ArrayList<>();
        for (String col : selectedCols) {
            int idx = ColumnResolver.resolve(schema, col);
            if (idx == -1) {
                throw new IllegalArgumentException("Column not found: " + col);
            }
            indices.add(idx);
        }

        List<Row> projectedRows = new ArrayList<>();

        for (Row r : rows) {
            List<String> values = new ArrayList<>();
            for (int idx : indices) {
                values.add(r.get(idx));
            }
            projectedRows.add(new Row(values));
        }

        return new QueryContext(projectedRows, selectedCols);
    }
}
