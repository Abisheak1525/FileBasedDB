package com.database.engine.service;

import java.util.List;

import com.database.engine.model.Row;

/**
 * Aggregates over one column. Empty values (and missing values from outer
 * joins) are treated like SQL NULL and skipped, so a newly added column does
 * not break SUM/AVG/MIN/MAX.
 */
public class AggregateService {

    public long count(List<Row> rows) {
        return rows.size();
    }

    private static boolean isNull(String v) {
        return v == null || v.isBlank();
    }

    public long sum(List<Row> rows, int columnIndex) {
        long total = 0;
        for (Row row : rows) {
            String v = row.get(columnIndex);
            if (!isNull(v)) {
                total += Long.parseLong(v.trim());
            }
        }
        return total;
    }

    /** Average of the non-empty values, rounded to 2 decimals; 0 when there are none. */
    public double avg(List<Row> rows, int columnIndex) {
        long total = 0;
        int count = 0;
        for (Row row : rows) {
            String v = row.get(columnIndex);
            if (!isNull(v)) {
                total += Long.parseLong(v.trim());
                count++;
            }
        }
        if (count == 0) {
            return 0;
        }
        return Math.round((double) total / count * 100.0) / 100.0;
    }

    /** Largest non-empty value, or NEGATIVE_INFINITY when there is none. */
    public double max(List<Row> rows, int idx) {
        double max = Double.NEGATIVE_INFINITY;
        for (Row r : rows) {
            String v = r.get(idx);
            if (!isNull(v)) {
                max = Math.max(max, Double.parseDouble(v.trim()));
            }
        }
        return max;
    }

    /** Smallest non-empty value, or POSITIVE_INFINITY when there is none. */
    public double min(List<Row> rows, int idx) {
        double min = Double.POSITIVE_INFINITY;
        for (Row r : rows) {
            String v = r.get(idx);
            if (!isNull(v)) {
                min = Math.min(min, Double.parseDouble(v.trim()));
            }
        }
        return min;
    }

}
