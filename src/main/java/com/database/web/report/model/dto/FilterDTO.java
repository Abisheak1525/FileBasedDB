package com.database.web.report.model.dto;

import com.database.web.report.model.FilterScope;

public class FilterDTO {

    private String column;
    private Operator operator;
    private String value;

    private FilterScope scope;

    public FilterDTO() {}

    public FilterScope getScope() {
        return scope;
    }

    public String getColumn() {
        return column;
    }

    public void setColumn(String column) {
        this.column = column;
    }

    public Operator getOperator() {
        return operator;
    }

    public void setOperator(Operator operator) {
        this.operator = operator;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }
}
