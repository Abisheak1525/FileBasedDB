package com.database.engine.util;
import java.util.List;

import com.database.engine.model.Row;

public class TablePrinter {

    public void printSchema(List<String> columns) {
        for (String col : columns) {
            System.out.print(col + "  |  ");
        }
        System.out.println();
    }

    public void printRows(List<Row> rows, int limit) {
        int l = 0;
        for (Row row : rows) {
            if(l++ == limit){
                break;
            }
            for (String v : row.getValues()) {
                System.out.print(v + "  |  ");
            }
            System.out.println();
        }
    }

    public void printRows(List<Row> rows) {
        for (Row row : rows) {
            for (String v : row.getValues()) {
                System.out.print(v + "  |  ");
            }
            System.out.println();
        }
    }
    
}
