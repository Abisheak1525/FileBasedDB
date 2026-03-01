package com.database.web.data.model;

import java.util.Map;

public class InsertRequest {

    private String table;
    private Map<String, String> values;

    public String getTable() {
        return table;
    }

    public void setTable(String table) {
        this.table = table;
    }

    public Map<String, String> getValues() {
        return values;
    }

    public void setValues(Map<String, String> values) {
        this.values = values;
    }
}
