package com.database.web.report;

import java.util.ArrayList;
import java.util.List;

import com.database.engine.expression.AggregateSpec;
import com.database.web.report.model.dto.MeasureDTO;

public class MeasureMapper {

    public static List<AggregateSpec> toAggregateSpecs(List<MeasureDTO> measures, String baseTable) {

        if (measures == null || measures.isEmpty()) {
            throw new IllegalArgumentException("Aggregation requires at least one measure");
        }

        List<AggregateSpec> specs = new ArrayList<>();

        for (MeasureDTO m : measures) {

            AggregateSpec.Type type = AggregateSpec.Type.valueOf(m.getType().name());

            String column = m.getColumn();

            if (type != AggregateSpec.Type.COUNT) {

                if (column == null || column.isBlank()) {
                    throw new IllegalArgumentException("Column required for " + type);
                }

                if (!column.contains(".")) {
                    column = baseTable + "." + column;
                }
            }

            specs.add(new AggregateSpec( type, column, m.getAlias()));
        }

        return specs;
    }
}
