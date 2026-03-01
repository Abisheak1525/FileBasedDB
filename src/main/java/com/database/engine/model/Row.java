package com.database.engine.model;

import java.util.ArrayList;
import java.util.List;

public class Row {

    private final List<String> values;

    public Row(List<String> values) {
        this.values = values;
    }

    public static Row fromLine(String line) {

        String[] parts = line.split("\\|", -1);
        List<String> values = new ArrayList<>();

        for (String p : parts) {
            values.add(p.trim());
        }

        return new Row(values);
    }

    public String get(int index) {
        return values.get(index);
    }

    public void set(int index, String value) {
        values.set(index, value.trim());
    }

    public String toLine() {
        return String.join("|", values);
    }

    public List<String> getValues() {
        return values;
    }

    public int getLength(){
        return values.size();
    }
}
