package com.database.engine.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

import org.junit.jupiter.api.Test;

import com.database.engine.model.Row;

class AggregateServiceTest {

    private final AggregateService agg = new AggregateService();

    private static List<Row> rows(String... values) {
        List<Row> rows = new ArrayList<>();
        for (String v : values) {
            rows.add(new Row(new ArrayList<>(Arrays.asList(v))));
        }
        return rows;
    }

    @Test
    void emptyValuesAreSkipped() {
        List<Row> rows = rows("10", "", "20", null);
        assertEquals(30, agg.sum(rows, 0));
        assertEquals(15.0, agg.avg(rows, 0));
        assertEquals(10.0, agg.min(rows, 0));
        assertEquals(20.0, agg.max(rows, 0));
        assertEquals(4, agg.count(rows));
    }

    @Test
    void averageIsRoundedToTwoDecimals() {
        assertEquals(3.33, agg.avg(rows("3", "3", "4"), 0));
    }

    @Test
    void averageDoesNotDependOnTheDefaultLocale() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.GERMANY); // decimal comma
            assertEquals(3.33, agg.avg(rows("3", "3", "4"), 0));
        } finally {
            Locale.setDefault(previous);
        }
    }

    @Test
    void sumDoesNotOverflowInt() {
        assertEquals(4_000_000_000L, agg.sum(rows("2000000000", "2000000000"), 0));
    }
}
