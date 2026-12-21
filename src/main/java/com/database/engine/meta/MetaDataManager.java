package com.database.engine.meta;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * Reads and writes tables.meta. One line per table:
 *
 *     table>column:type;column:type
 *
 * Every change rewrites the whole file through {@link MetaFiles#writeLines},
 * so the file never gains blank lines and a column is never glued onto the
 * previous one. Lines are parsed leniently (blank lines and a trailing ';' are
 * ignored) so files written by older versions keep working.
 */
public class MetaDataManager {

    private final File metadata;

    public MetaDataManager(File metadata) throws IOException {
        this.metadata = metadata;
        metadata.createNewFile();
    }

    // ---------------------------------------------------------------------
    // Parsing helpers
    // ---------------------------------------------------------------------

    private static String tableOf(String line) {
        int sep = line.indexOf('>');
        return sep < 0 ? null : line.substring(0, sep).trim();
    }

    /** Column definitions of a line as [name, type] pairs. */
    private static List<String[]> columnsOf(String line) {
        List<String[]> columns = new ArrayList<>();
        int sep = line.indexOf('>');
        if (sep < 0) {
            return columns;
        }
        for (String def : line.substring(sep + 1).split(";")) {
            if (def.isBlank()) {
                continue;
            }
            String[] parts = def.split(":");
            String name = parts[0].trim();
            String type = parts.length > 1 ? parts[1].trim() : "";
            columns.add(new String[] { name, type });
        }
        return columns;
    }

    private static String format(String table, List<String[]> columns) {
        StringBuilder sb = new StringBuilder(table).append('>');
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                sb.append(';');
            }
            sb.append(columns.get(i)[0]).append(':').append(columns.get(i)[1]);
        }
        return sb.toString();
    }

    private List<String> lines() throws IOException {
        return MetaFiles.readLines(metadata);
    }

    private String findLine(String table) throws IOException {
        for (String line : lines()) {
            if (table.equals(tableOf(line))) {
                return line;
            }
        }
        return null;
    }

    private List<String[]> requireColumns(String table) throws IOException {
        String line = findLine(table);
        if (line == null) {
            throw new IllegalArgumentException("Table does not exist: " + table);
        }
        return columnsOf(line);
    }

    // ---------------------------------------------------------------------
    // Queries
    // ---------------------------------------------------------------------

    public synchronized boolean tableExists(String tableName) throws IOException {
        return findLine(tableName) != null;
    }

    /** The stored name of a table matching {@code tableName} ignoring case, or null. */
    public synchronized String findTableIgnoreCase(String tableName) throws IOException {
        for (String line : lines()) {
            String name = tableOf(line);
            if (name != null && name.equalsIgnoreCase(tableName)) {
                return name;
            }
        }
        return null;
    }

    /** The schema part of a table's line ("col:type;col:type"), or null if absent. */
    public synchronized String getSchema(String tableName) throws IOException {
        String line = findLine(tableName);
        return line == null ? null : line.substring(line.indexOf('>') + 1);
    }

    public synchronized int getColumnIndex(String tableName, String columnName) throws IOException {
        List<String[]> columns = requireColumns(tableName);
        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i)[0].equalsIgnoreCase(columnName)) {
                return i;
            }
        }
        throw new IllegalArgumentException(
            "Column '" + columnName + "' not found in table " + tableName
        );
    }

    public synchronized int getColumnCount(String tableName) throws IOException {
        String line = findLine(tableName);
        return line == null ? -1 : columnsOf(line).size();
    }

    public synchronized List<String> getColumns(String tableName) throws IOException {
        List<String> names = new ArrayList<>();
        for (String[] column : requireColumns(tableName)) {
            names.add(column[0]);
        }
        return names;
    }

    public synchronized List<String> getColumnTypes(String tableName) throws IOException {
        List<String> types = new ArrayList<>();
        for (String[] column : requireColumns(tableName)) {
            types.add(column[1]);
        }
        return types;
    }

    public synchronized List<String> getTableNames() throws IOException {
        List<String> names = new ArrayList<>();
        for (String line : lines()) {
            String name = tableOf(line);
            if (name != null && !name.isEmpty()) {
                names.add(name);
            }
        }
        return names;
    }

    /** "STRING" or "INTEGER"; "STRING" when the table or column is unknown. */
    public synchronized String getColumnType(String table, String col) throws IOException {
        String line = findLine(table);
        if (line != null) {
            for (String[] column : columnsOf(line)) {
                if (column[0].equalsIgnoreCase(col)) {
                    return column[1].equalsIgnoreCase("string") ? "STRING" : "INTEGER";
                }
            }
        }
        return "STRING";
    }

    // ---------------------------------------------------------------------
    // Changes
    // ---------------------------------------------------------------------

    /** Adds a table line; {@code schema} is "col:type;col:type" (trailing ';' allowed). */
    public synchronized void addTable(String tname, String schema) throws IOException {
        List<String> lines = lines();
        for (String line : lines) {
            if (tname.equals(tableOf(line))) {
                throw new IllegalArgumentException("Table already exists: " + tname);
            }
        }
        lines.add(format(tname, columnsOf(tname + ">" + schema)));
        MetaFiles.writeLines(metadata, lines);
    }

    public synchronized void addColumn(String table, String column, String type) throws IOException {
        List<String> lines = lines();
        boolean found = false;

        for (int i = 0; i < lines.size(); i++) {
            if (!table.equals(tableOf(lines.get(i)))) {
                continue;
            }
            List<String[]> columns = columnsOf(lines.get(i));
            for (String[] c : columns) {
                if (c[0].equalsIgnoreCase(column)) {
                    throw new IllegalArgumentException("Column already exists: " + column);
                }
            }
            columns.add(new String[] { column, type.toLowerCase() });
            lines.set(i, format(table, columns));
            found = true;
        }

        if (!found) {
            throw new IllegalArgumentException("Table does not exist: " + table);
        }
        MetaFiles.writeLines(metadata, lines);
    }

    public synchronized void removeTable(String tableName) throws IOException {
        List<String> lines = lines();
        lines.removeIf(line -> tableName.equals(tableOf(line)));
        MetaFiles.writeLines(metadata, lines);
        System.out.println("Table removed: " + tableName);
    }

    public synchronized void removeColumn(String tableName, String column) throws IOException {
        List<String> lines = lines();
        for (int i = 0; i < lines.size(); i++) {
            if (tableName.equals(tableOf(lines.get(i)))) {
                List<String[]> columns = columnsOf(lines.get(i));
                columns.removeIf(c -> c[0].equalsIgnoreCase(column));
                lines.set(i, format(tableName, columns));
            }
        }
        MetaFiles.writeLines(metadata, lines);
        System.out.println("Column removed: " + column + " from table: " + tableName);
    }

    public synchronized void renameColumn(String tableName, String oldCol, String newCol) throws IOException {
        List<String> lines = lines();
        for (int i = 0; i < lines.size(); i++) {
            if (tableName.equals(tableOf(lines.get(i)))) {
                List<String[]> columns = columnsOf(lines.get(i));
                for (String[] c : columns) {
                    if (c[0].equalsIgnoreCase(oldCol)) {
                        c[0] = newCol;
                    }
                }
                lines.set(i, format(tableName, columns));
            }
        }
        MetaFiles.writeLines(metadata, lines);
    }

    public synchronized void renameTable(String oldName, String newName) throws IOException {
        List<String> lines = lines();
        for (int i = 0; i < lines.size(); i++) {
            if (oldName.equals(tableOf(lines.get(i)))) {
                lines.set(i, format(newName, columnsOf(lines.get(i))));
            }
        }
        MetaFiles.writeLines(metadata, lines);
    }
}
