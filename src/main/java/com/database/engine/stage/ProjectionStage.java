package com.database.engine.stage;
import java.util.List;

import com.database.engine.model.QueryContext;

public class ProjectionStage implements QueryStage {

    private final List<String> selectedColumns;

    public ProjectionStage(List<String> selectedColumns) {
        this.selectedColumns = selectedColumns;
    }

    @Override
    public QueryContext apply(QueryContext input) {

        if (selectedColumns == null || selectedColumns.isEmpty()) {
            return input;
        }

        return input.project(selectedColumns);
    }
    
}