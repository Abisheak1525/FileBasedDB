package com.database.engine.service;
import java.io.IOException;
import java.util.List;
import java.util.function.IntFunction;

import com.database.engine.expression.Condition;
import com.database.engine.expression.ConditionFactory;
import com.database.engine.expression.conditions.ContainsCondition;
import com.database.engine.expression.conditions.EndsWithCondition;
import com.database.engine.expression.conditions.EqualsCondition;
import com.database.engine.expression.conditions.NumericEqualsCondition;
import com.database.engine.expression.conditions.NumericGreaterThanCondition;
import com.database.engine.expression.conditions.NumericGreaterThanOrEqualsCondition;
import com.database.engine.expression.conditions.NumericLessThanCondition;
import com.database.engine.expression.conditions.NumericLessThanOrEqualCondition;
import com.database.engine.expression.conditions.SqlLikeCondition;
import com.database.engine.expression.conditions.StartsWithCondition;
import com.database.engine.meta.MetaDataManager;
import com.database.engine.model.ColumnResolver;

public class QueryService {

    private final MetaDataManager meta;

    public QueryService(MetaDataManager meta) {
        this.meta = meta;
    }

    public Condition equals(String col, String val, List<String> schema) {
        return indexCondition(col, schema, i -> new EqualsCondition(i, val));
    }

    public Condition contains(String col, String val, List<String> schema) {
        return indexCondition(col, schema, i -> new ContainsCondition(i, val));
    }

    public Condition startsWith(String col, String val, List<String> schema) {
        return indexCondition(col, schema, i -> new StartsWithCondition(i, val));
    }

    public Condition endsWith(String col, String val, List<String> schema) {
        return indexCondition(col, schema, i -> new EndsWithCondition(i, val));
    }

    public Condition greaterThan(String col, double val, List<String> schema) {
        return indexCondition(col, schema, i -> new NumericGreaterThanCondition(i, val));
    }

    public Condition lessThan(String col, double val, List<String> schema) {
        return indexCondition(col, schema, i -> new NumericLessThanCondition(i, val));
    }

    public Condition numericEquals(String col, double val, List<String> schema) {
        return indexCondition(col, schema, i -> new NumericEqualsCondition(i, val));
    }

    public Condition like(String col, String pattern, List<String> schema) {
        int idx = ColumnResolver.resolve(schema, col);
        if (idx == -1) {
            throw new IllegalArgumentException("Column not found: " + col);
        }
        return new SqlLikeCondition(idx, pattern);
    }

    public Condition and(Condition a, Condition b) {
        return ConditionFactory.and(a, b);
    }

    public Condition or(Condition a, Condition b) {
        return ConditionFactory.or(a, b);
    }

    private Condition indexCondition(String col, List<String> schema, IntFunction<Condition> builder) {
        int idx = ColumnResolver.resolve(schema, col);
        if (idx == -1) {
            throw new IllegalArgumentException("Column not found: " + col);
        }
        return builder.apply(idx);
    }

    public int getColumnIndex(String table, String col) throws IOException {
        return meta.getColumnIndex(table, col);
    }

    public Condition greaterThanEquals(String col, double val, List<String> schema) {
        return indexCondition(col, schema, i -> new NumericGreaterThanOrEqualsCondition(i, val));
    }

    public Condition lessThanEquals(String col, double val, List<String> schema) {
        return indexCondition(col, schema, i -> new NumericLessThanOrEqualCondition(i, val));
    }
}
