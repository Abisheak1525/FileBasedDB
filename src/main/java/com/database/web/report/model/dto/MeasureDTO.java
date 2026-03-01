package com.database.web.report.model.dto;

public class MeasureDTO {

    public enum Type {
        COUNT,
        SUM,
        AVG,
        MAX,
        MIN
    }

    private Type type;
    private String column;
    private String alias;

    public MeasureDTO() {}

    public String getAlias() {
        return alias;
    }

    public void setAlias(String alias) {
        this.alias = alias;
    }

    public Type getType() {
        return type;
    }

    public void setType(Type type) {
        this.type = type;
    }

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }
}
