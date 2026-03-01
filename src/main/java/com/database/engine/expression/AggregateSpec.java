package com.database.engine.expression;

public class AggregateSpec {

    public enum Type {
        COUNT, SUM, AVG, MIN, MAX
    }

    public final Type type;
    public final String column;
    private final String alias;

    public AggregateSpec(Type type, String column, String alias) {
        this.type = type;
        this.column = column;
        this.alias = alias;
    }

    public AggregateSpec(Type type, String column) {
        this.type = type;
        this.column = column;
        this.alias = null;
    }

    public String getAlias() {
        return alias;
    }

    public String getOutputColumnName() {
        if (alias != null && !alias.isBlank()) {
            return alias;
        }

        if (type == Type.COUNT) {
            return "count";
        }

        return type.name().toLowerCase() + "(" + column + ")";
    }
}
