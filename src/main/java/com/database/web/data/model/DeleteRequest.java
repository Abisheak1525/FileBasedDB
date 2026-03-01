package com.database.web.data.model;

public class DeleteRequest {
    private String table;
    private String id;

    public String getTable() { return table; }
    public void setTable(String table) { this.table = table; }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
}
