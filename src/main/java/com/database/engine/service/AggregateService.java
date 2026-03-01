package com.database.engine.service;

import java.util.List;

import com.database.engine.model.Row;

public class AggregateService {

    public long count(List<Row> rows) {
        return rows.size();
    }

    public int sum(List<Row> rows, int columnIndex) {
        int total = 0;
        for (Row row : rows) {
            total += Integer.parseInt(row.get(columnIndex));
        }
        return total;
    }

    public double avg(List<Row> rows, int columnIndex) {
        if (rows.isEmpty())
            return 0;
        return Double.parseDouble(String.format("%.2f", (double) sum(rows, columnIndex) / rows.size()));
    }

    public double max(List<Row> rows, int idx) {
        double max = Double.NEGATIVE_INFINITY;
        for (Row r : rows) {
            double v = Double.parseDouble(r.get(idx));
            if (v > max) max = v;
        }
        return max;
    }

    public double min(List<Row> rows, int idx) {
        double min = Double.POSITIVE_INFINITY;
        for (Row r : rows) {
            double v = Double.parseDouble(r.get(idx));
            if (v < min) min = v;
        }
        return min;
    }

}

