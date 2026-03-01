package com.database.engine.model;

import java.util.ArrayList;
import java.util.List;

public class ColumnResolver {

    public static int resolve(List<String> schema, String input) {

        if (schema.contains(input)) {
            return schema.indexOf(input);
        }

        List<Integer> matches = new ArrayList<>();

        for (int i = 0; i < schema.size(); i++){
            String col = schema.get(i);

            if (col.endsWith("." + input)) {
                matches.add(i);
            }
        }

        if (matches.size() == 1) {
            return matches.get(0);
        }

        if (matches.isEmpty()) {
            throw new IllegalArgumentException(
                "Column not found: " + input
            );
        }

        throw new IllegalArgumentException(
            "Ambiguous column: " + input +
            " (use table-name.column)"
        );
    }
}
