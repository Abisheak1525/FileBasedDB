package com.database.web.data.model;

import java.util.Map;

public class UpdateRequest {

    private String table;
    private Where where;
    private Map<String, String> set;

    public static class Where {
        private String id;

        public String getId() { return id; }
        public void setId(String id) { this.id = id; }
    }

    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }

    public Where getWhere() { return where; }
    public void setWhere(Where where) { this.where = where; }

    public Map<String, String> getSet() { return set; }
    public void setSet(Map<String, String> set) { this.set = set; }
}