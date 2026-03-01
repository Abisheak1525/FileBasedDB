package com.database.engine.stage;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import com.database.engine.model.ColumnResolver;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;

public class SecondMINQuery implements  QueryStage {
    private final String groupColumn;
    private final String valueColumn;

    public SecondMINQuery(String groupColumn, String valueColumn) {
        this.groupColumn = groupColumn;
        this.valueColumn = valueColumn;
    }

    @Override
    public QueryContext apply(QueryContext input) {
        int groupIdx = ColumnResolver.resolve(input.schema, groupColumn);
        int valueIdx = ColumnResolver.resolve(input.schema, valueColumn);

        Map<String, Row> best = new HashMap<>();

        for(Row row : input.rows){
            String k = row.get(groupIdx);
            int value = Integer.parseInt(row.get(valueIdx));

            if(!best.containsKey(k)){
                best.put(k, row);
            }
            else{
                int exist = Integer.parseInt(best.get(k).get(valueIdx));

                if(value < exist){
                    best.put(k, row);
                }
            }
        }

        return new QueryContext(
            new ArrayList<>(best.values()),
            input.schema
        );
    }
    
}

