package com.database.engine.stage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import com.database.engine.expression.OrderBySpec;
import com.database.engine.model.ColumnResolver;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;

public class OrderByStage implements QueryStage {

    private final OrderBySpec spec;

    public OrderByStage(OrderBySpec spec) {
        this.spec = spec;
    }

    @Override
    public QueryContext apply(QueryContext input) {

        if (spec == null || spec.columns.isEmpty()) {
            return input;
        }

        
        List<Row> sorted = new ArrayList<>(input.rows);
        
        List<Integer> indexes = new ArrayList<>();
        for(OrderBySpec.OrderColumn col : spec.columns){
            indexes.add(ColumnResolver.resolve(input.schema, col.column));
        }
        
        Comparator<Row> cmp = (r1, r2) -> {
            for(int i = 0; i < spec.columns.size(); i++){
                
                int idx = indexes.get(i);
                OrderBySpec.OrderColumn col = spec.columns.get(i);

                String v1 = r1.get(idx);
                String v2 = r2.get(idx);

                int result;
    
                if (isNumeric(v1) && isNumeric(v2)) {
                    result = Double.compare(
                        Double.parseDouble(v1),
                        Double.parseDouble(v2)
                    );
                }
                else {
                    result =  v1.compareTo(v2);
                }

                if(result != 0){
                    return col.ascending ? result : -result;
                }
            }
            return 0;
        };

        sorted.sort(cmp);

        return new QueryContext(sorted, input.schema);
    }

    private boolean isNumeric(String s) {
        try {
            Double.valueOf(s);
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}