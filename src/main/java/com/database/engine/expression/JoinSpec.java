package com.database.engine.expression;
import java.util.List;

import com.database.engine.model.Row;

public class JoinSpec {
    public final int joinType;
    public final List<Row> rightRows;
    public final List<String> rightSchema;
    public final JoinCondition condition;
    public final String tableName;

    public JoinSpec(int joinType, List<Row> rightRows, List<String> rightSchema, JoinCondition condition, String tabelName) {
        this.joinType = joinType;
        this.rightRows = rightRows;
        this.rightSchema = rightSchema;
        this.condition = condition;
        this.tableName = tabelName;
    }
}
