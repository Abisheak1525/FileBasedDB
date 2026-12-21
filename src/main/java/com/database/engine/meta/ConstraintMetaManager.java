package com.database.engine.meta;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Reads and writes constraints.meta:
 *
 *     TABLE employee
 *     PK id
 *     FK dept_id department id
 *
 * Every change rewrites the whole file through {@link MetaFiles#writeLines}
 * (no blank lines, always newline-terminated).
 */
public class ConstraintMetaManager {

    private final File file;

    public ConstraintMetaManager(File file) throws IOException {
        this.file = file;

        if (!file.exists()) {
            file.createNewFile();
        }
    }

    private static String[] tokens(String line) {
        return line.trim().split("\\s+");
    }

    private static boolean isTableLine(String line) {
        return line.startsWith("TABLE ");
    }

    private static boolean isFkLine(String line) {
        return line.startsWith("FK ");
    }

    // ---------------------------------------------------------------------
    // Creation
    // ---------------------------------------------------------------------

    /**
     * Writes a complete table block in one step.
     * Each foreign key is {column, refTable, refColumn}.
     */
    public synchronized void addTable(String tableName, String primaryKey, List<String[]> foreignKeys)
            throws IOException {
        List<String> lines = MetaFiles.readLines(file);
        lines.add("TABLE " + tableName);
        if (primaryKey != null && !primaryKey.isBlank()) {
            lines.add("PK " + primaryKey);
        }
        if (foreignKeys != null) {
            for (String[] fk : foreignKeys) {
                lines.add("FK " + fk[0] + " " + fk[1] + " " + fk[2]);
            }
        }
        MetaFiles.writeLines(file, lines);
    }

    /** Appends a TABLE line. Prefer {@link #addTable(String, String, List)}. */
    public synchronized void addTable(String tableName) throws IOException {
        appendLine("TABLE " + tableName);
    }

    /** Appends a PK line to the last table block. */
    public synchronized void addPrimaryKey(String column) throws IOException {
        appendLine("PK " + column);
    }

    /** Appends an FK line to the last table block. */
    public synchronized void addForeignKey(String column, String refTable, String refColumn) throws IOException {
        appendLine("FK " + column + " " + refTable + " " + refColumn);
    }

    private void appendLine(String line) throws IOException {
        List<String> lines = MetaFiles.readLines(file);
        lines.add(line);
        MetaFiles.writeLines(file, lines);
    }

    // ---------------------------------------------------------------------
    // Queries
    // ---------------------------------------------------------------------

    public synchronized Map<String, TableConstraint> load() throws IOException {
        Map<String, TableConstraint> map = new HashMap<>();
        TableConstraint current = null;

        for (String line : MetaFiles.readLines(file)) {
            String[] p = tokens(line);

            if (isTableLine(line) && p.length >= 2) {
                current = new TableConstraint();
                current.table = p[1];
                map.put(p[1], current);
            } else if (current == null) {
                continue;
            } else if (line.startsWith("PK ") && p.length >= 2) {
                current.primaryKey = p[1];
            } else if (isFkLine(line) && p.length >= 4) {
                ForeignKey fk = new ForeignKey();
                fk.column = p[1];
                fk.refTable = p[2];
                fk.refColumn = p[3];
                current.foreignKeys.add(fk);
            }
        }

        return map;
    }

    public synchronized String getPrimaryKey(String tableName) throws IOException {
        TableConstraint tc = load().get(tableName);
        return tc == null ? null : tc.primaryKey;
    }

    /** Foreign keys of a table as [column, refTable, refColumn] lists. */
    public synchronized List<List<String>> getForeginKeys(String tableName) throws IOException {
        List<List<String>> foreignKeys = new ArrayList<>();
        TableConstraint tc = load().get(tableName);
        if (tc != null) {
            for (ForeignKey fk : tc.foreignKeys) {
                foreignKeys.add(new ArrayList<>(List.of(fk.column, fk.refTable, fk.refColumn)));
            }
        }
        return foreignKeys;
    }

    // ---------------------------------------------------------------------
    // Changes
    // ---------------------------------------------------------------------

    /** Adds an FK line inside the table's block; no-op if the table is unknown or the FK exists. */
    public synchronized void addForeignKey(String table, String column, String refTable, String refColumn)
            throws IOException {

        List<String> lines = MetaFiles.readLines(file);
        int blockStart = -1;
        int blockEnd = lines.size();

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (isTableLine(line)) {
                if (blockStart >= 0) {
                    blockEnd = i;
                    break;
                }
                if (tokens(line)[1].equalsIgnoreCase(table)) {
                    blockStart = i;
                }
            }
        }

        if (blockStart < 0) {
            return;
        }

        for (int i = blockStart + 1; i < blockEnd; i++) {
            String[] p = tokens(lines.get(i));
            if (isFkLine(lines.get(i)) && p.length >= 4 && p[1].equalsIgnoreCase(column)) {
                return;
            }
        }

        lines.add(blockEnd, "FK " + column + " " + refTable + " " + refColumn);
        MetaFiles.writeLines(file, lines);
    }

    /**
     * Removes the table's block and every foreign key in other tables that
     * references it (otherwise they would point at a table that is gone).
     */
    public synchronized void removeTable(String tableName) throws IOException {

        List<String> updated = new ArrayList<>();
        boolean insideTarget = false;

        for (String line : MetaFiles.readLines(file)) {
            String[] p = tokens(line);

            if (isTableLine(line)) {
                insideTarget = p.length >= 2 && p[1].equalsIgnoreCase(tableName);
                if (insideTarget) {
                    continue;
                }
            }
            if (insideTarget) {
                continue;
            }
            if (isFkLine(line) && p.length >= 4 && p[2].equalsIgnoreCase(tableName)) {
                continue;
            }
            updated.add(line);
        }

        MetaFiles.writeLines(file, updated);
        System.out.println("Constraint metadata removed for table: " + tableName);
    }

    /** Removes FKs on this column and FKs in other tables that reference it. */
    public synchronized void removeColumn(String tableName, String column) throws IOException {

        List<String> updated = new ArrayList<>();
        boolean insideTable = false;

        for (String line : MetaFiles.readLines(file)) {
            String[] p = tokens(line);

            if (isTableLine(line)) {
                insideTable = p.length >= 2 && p[1].equalsIgnoreCase(tableName);
                updated.add(line);
                continue;
            }

            if (isFkLine(line) && p.length >= 4) {
                if (insideTable && p[1].equalsIgnoreCase(column)) {
                    continue;
                }
                if (p[2].equalsIgnoreCase(tableName) && p[3].equalsIgnoreCase(column)) {
                    continue;
                }
            }

            updated.add(line);
        }

        MetaFiles.writeLines(file, updated);
        System.out.println("Constraint cleanup complete for column: " + column + " in table: " + tableName);
    }

    public synchronized void renameColumn(String tableName, String oldCol, String newCol) throws IOException {

        List<String> result = new ArrayList<>();
        boolean insideTable = false;

        for (String line : MetaFiles.readLines(file)) {
            String[] p = tokens(line);

            if (isTableLine(line)) {
                insideTable = p.length >= 2 && p[1].equalsIgnoreCase(tableName);
                result.add(line);
                continue;
            }

            if (insideTable && line.startsWith("PK ") && p.length >= 2 && p[1].equalsIgnoreCase(oldCol)) {
                result.add("PK " + newCol);
                continue;
            }

            if (isFkLine(line) && p.length >= 4) {
                String col = p[1];
                String refCol = p[3];
                if (insideTable && col.equalsIgnoreCase(oldCol)) {
                    col = newCol;
                }
                if (p[2].equalsIgnoreCase(tableName) && refCol.equalsIgnoreCase(oldCol)) {
                    refCol = newCol;
                }
                result.add("FK " + col + " " + p[2] + " " + refCol);
                continue;
            }

            result.add(line);
        }

        MetaFiles.writeLines(file, result);
    }

    public synchronized void renameTable(String oldName, String newName) throws IOException {

        List<String> result = new ArrayList<>();

        for (String line : MetaFiles.readLines(file)) {
            String[] p = tokens(line);

            if (isTableLine(line) && p.length >= 2 && p[1].equalsIgnoreCase(oldName)) {
                result.add("TABLE " + newName);
                continue;
            }

            if (isFkLine(line) && p.length >= 4 && p[2].equalsIgnoreCase(oldName)) {
                result.add("FK " + p[1] + " " + newName + " " + p[3]);
                continue;
            }

            result.add(line);
        }

        MetaFiles.writeLines(file, result);
    }
}
