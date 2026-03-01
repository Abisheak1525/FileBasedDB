package com.database.engine.expression;

import java.util.ArrayList;
import java.util.List;

public class OrderBySpec {
    public static class OrderColumn {
        public final String column;
        public final boolean ascending;

        public OrderColumn(String column, boolean ascending) {
            this.column = column;
            this.ascending = ascending;
        }
    }

    public List<OrderColumn> columns = new ArrayList<>();
    public OrderBySpec(List<OrderColumn> columns) {
        this.columns = columns; 
    }

}
