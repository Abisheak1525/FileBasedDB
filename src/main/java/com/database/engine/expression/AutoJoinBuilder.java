package com.database.engine.expression;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.database.engine.expression.conditions.EqualsJoinCondition;
import com.database.engine.meta.ForeignKey;
import com.database.engine.meta.TableConstraint;
import com.database.engine.model.ColumnResolver;
import com.database.engine.model.Database;
import com.database.engine.model.QueryContext;
import com.database.engine.stage.JoinStage;

public class AutoJoinBuilder {

    public static JoinStage build(Database db, Map<String, TableConstraint> meta, List<String> tables) throws IOException {

        if (tables.size() < 2) {
            throw new IllegalArgumentException("At least 2 tables required");
        }

        JoinStage joinStage = new JoinStage();

        String base = tables.get(0);
        Set<String> joined = new HashSet<>();
        joined.add(base);

        List<String> currentSchema = QueryContext.AddUniqueSchema(db.getColumns(base), base);

        while (joined.size() < tables.size()) {

            boolean progress = false;

            for (String candidate : tables) {
                if (joined.contains(candidate)) {
                    continue;
                }

                for (String leftTable : joined) {

                    JoinSpec spec = tryBuildJoin(
                            db, meta, leftTable, candidate, currentSchema);

                    if (spec != null) {
                        joinStage.addJoin(spec);

                        currentSchema.addAll(
                                QueryContext.AddUniqueSchema(
                                        db.getColumns(candidate),
                                        candidate));

                        joined.add(candidate);
                        progress = true;
                        break;
                    }
                }
                if (progress) {
                    break;
                }
            }

            if (!progress) {
                throw new IllegalStateException(
                        "No join path found for tables: " + tables);
            }
        }

        return joinStage;
    }

    private static JoinSpec tryBuildJoin(Database db, Map<String, TableConstraint> meta, String leftTable, String rightTable, List<String> currentSchema) throws IOException {

        TableConstraint left = meta.get(leftTable);
        TableConstraint right = meta.get(rightTable);

        // A table without a constraint block simply has no foreign keys.
        List<ForeignKey> leftFks = left == null ? List.of() : left.foreignKeys;
        List<ForeignKey> rightFks = right == null ? List.of() : right.foreignKeys;

        // LEFT → RIGHT (FK)
        for (ForeignKey fk : leftFks) {
            if (fk.refTable.equals(rightTable)) {
                if (fk.column == null || fk.refColumn == null) {
                    throw new IllegalStateException(
                        "Invalid FK definition in table: " + leftTable
                    );
                }

                int leftIdx = ColumnResolver.resolve(
                        currentSchema, leftTable + "." + fk.column);

                int rightIdx = ColumnResolver.resolve(
                        db.getColumns(rightTable), fk.refColumn);

                return new JoinSpec(
                        2,
                        db.getTable(rightTable).selectAll(),
                        db.getColumns(rightTable),
                        new EqualsJoinCondition(leftIdx, rightIdx),
                        rightTable);
            }
        }

        // RIGHT → LEFT (FK)
        for (ForeignKey fk : rightFks) {
            if (fk.refTable.equals(leftTable)) {

                if (fk.column == null || fk.refColumn == null) {
                    throw new IllegalStateException(
                        "Invalid FK definition in table: " + rightTable
                    );
                }

                // right.fk.column references left.fk.refColumn (not necessarily the PK)
                int leftIdx = ColumnResolver.resolve(
                        currentSchema,
                        leftTable + "." + fk.refColumn);

                int rightIdx = ColumnResolver.resolve(
                        db.getColumns(rightTable), fk.column);

                return new JoinSpec(
                        2,
                        db.getTable(rightTable).selectAll(),
                        db.getColumns(rightTable),
                        new EqualsJoinCondition(leftIdx, rightIdx),
                        rightTable);
            }
        }

        return null;
    }
}
