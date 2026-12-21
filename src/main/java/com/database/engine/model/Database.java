package com.database.engine.model;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import com.database.engine.meta.ConstraintMetaManager;
import com.database.engine.meta.MetaDataManager;
import com.database.engine.service.QueryService;

public class Database {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final int MAX_NAME_LENGTH = 64;

    /** Names Windows refuses as file names; tables are stored as files. */
    private static final Set<String> RESERVED_FILE_NAMES = Set.of(
            "CON", "PRN", "AUX", "NUL",
            "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
            "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9");

    /** Column types the engine understands. */
    public static final List<String> COLUMN_TYPES = List.of("int", "string");

    private final File tableDir;
    private final MetaDataManager meta;
    private final QueryService queryService;
    private final ConstraintMetaManager constraintMeta;

    public Database(String dbName) throws IOException {

        File db = new File(dbName);

        File metaDir = new File(db, "metadata");
        ensureDirectory(metaDir);

        tableDir = new File(db, "tables");
        ensureDirectory(tableDir);

        File tableMetaFile = new File(metaDir, "tables.meta");
        meta = new MetaDataManager(tableMetaFile);

        File constraintMetaFile = new File(metaDir, "constraints.meta");
        constraintMeta = new ConstraintMetaManager(constraintMetaFile);

        queryService = new QueryService(meta);
    }

    private static void ensureDirectory(File dir) throws IOException {
        if (!dir.isDirectory() && !dir.mkdirs() && !dir.isDirectory()) {
            throw new IOException("Cannot create database directory: " + dir.getAbsolutePath());
        }
    }

    // ---------------------------------------------------------------------
    // Validation
    // ---------------------------------------------------------------------

    /** Throws IllegalArgumentException unless {@code name} is a safe identifier. */
    public static void validateName(String kind, String name) {
        if (name == null || !IDENTIFIER.matcher(name).matches()) {
            throw new IllegalArgumentException(kind + " name '" + name
                    + "' is invalid: use letters, digits and '_' only, starting with a letter or '_'");
        }
        if (name.length() > MAX_NAME_LENGTH) {
            throw new IllegalArgumentException(kind + " name is longer than " + MAX_NAME_LENGTH + " characters");
        }
    }

    private static void validateTableName(String name) {
        validateName("Table", name);
        if (RESERVED_FILE_NAMES.contains(name.toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Table name '" + name + "' is reserved by the operating system");
        }
    }

    /** Returns "int" or "string", or throws IllegalArgumentException. */
    public static String normalizeType(String type) {
        String t = type == null ? "" : type.trim().toLowerCase(Locale.ROOT);
        if (t.equals("integer")) {
            t = "int";
        }
        if (!COLUMN_TYPES.contains(t)) {
            throw new IllegalArgumentException("Unsupported type '" + type + "': use int or string");
        }
        return t;
    }

    /**
     * Table names are file names, and Windows file names ignore case, so a
     * new name must not match an existing table in any letter case.
     */
    private void ensureTableNameFree(String name, String except) throws IOException {
        String existing = meta.findTableIgnoreCase(name);
        if (existing != null && !existing.equals(except)) {
            throw new IllegalArgumentException("Table already exists: " + existing);
        }
    }

    private void ensureColumnNameFree(String table, String column, String except) throws IOException {
        for (String c : meta.getColumns(table)) {
            if (c.equalsIgnoreCase(column) && !c.equalsIgnoreCase(except == null ? "" : except)) {
                throw new IllegalArgumentException("Column already exists: " + c);
            }
        }
    }

    private void createEmptyDataFile(String tableName) throws IOException {
        File file = new File(tableDir, tableName);
        if (file.exists() && file.length() > 0) {
            throw new IllegalArgumentException("A data file named '" + tableName
                    + "' already exists in " + tableDir.getAbsolutePath() + "; remove it first");
        }
        if (!file.exists() && !file.createNewFile()) {
            throw new IOException("Failed to create data file for table " + tableName);
        }
    }

    // ---------------------------------------------------------------------
    // Tables
    // ---------------------------------------------------------------------

    /**
     * Console create: schema "col:type;col:type", foreign keys
     * "col->table.col,col->table.col" (optional).
     */
    public void createTable(String tableName, String schema, String primaryKey, String foreignKeys) throws IOException {

        validateTableName(tableName);
        ensureTableNameFree(tableName, null);

        List<String> columnNames = new ArrayList<>();
        StringBuilder normalized = new StringBuilder();
        for (String def : schema.split(";")) {
            if (def.isBlank()) {
                continue;
            }
            String[] kv = def.trim().split(":");
            if (kv.length != 2) {
                throw new IllegalArgumentException("Invalid column definition '" + def + "': use name:type");
            }
            String col = kv[0].trim();
            validateName("Column", col);
            for (String existing : columnNames) {
                if (existing.equalsIgnoreCase(col)) {
                    throw new IllegalArgumentException("Duplicate column: " + col);
                }
            }
            columnNames.add(col);
            if (normalized.length() > 0) {
                normalized.append(';');
            }
            normalized.append(col).append(':').append(normalizeType(kv[1]));
        }
        if (columnNames.isEmpty()) {
            throw new IllegalArgumentException("A table needs at least one column");
        }
        if (primaryKey == null || !columnNames.contains(primaryKey.trim())) {
            throw new IllegalArgumentException("Primary key must be one of the columns: " + columnNames);
        }
        if (!columnNames.get(0).equals(primaryKey.trim())) {
            throw new IllegalArgumentException("The primary key must be the first column");
        }

        // Parse FK string: col->table.col,col->table.col
        List<String[]> fkList = new ArrayList<>();
        if (foreignKeys != null && !foreignKeys.isBlank()) {

            for (String fk : foreignKeys.split(",")) {

                // dept_id->department.id
                String[] parts = fk.trim().split("->");
                if (parts.length != 2) {
                    throw new IllegalArgumentException(
                            "Invalid FK format: " + fk);
                }

                String column = parts[0].trim();

                String[] ref = parts[1].trim().split("\\.");
                if (ref.length != 2) {
                    throw new IllegalArgumentException(
                            "Invalid FK reference: " + fk);
                }

                if (!columnNames.contains(column)) {
                    throw new IllegalArgumentException("FK column is not in the schema: " + column);
                }
                fkList.add(new String[] { column, ref[0].trim(), ref[1].trim() });
            }
        }

        createEmptyDataFile(tableName);
        meta.addTable(tableName, normalized.toString());
        constraintMeta.addTable(tableName, primaryKey.trim(), fkList);

        System.out.println("Table created with constraints");
    }

    /** Creates a table whose only column is its primary key. */
    public void createTable(String tableName, String primaryKey, String type) throws IOException {
        validateTableName(tableName);
        validateName("Primary key", primaryKey);
        String normalizedType = normalizeType(type);
        ensureTableNameFree(tableName, null);

        createEmptyDataFile(tableName);
        meta.addTable(tableName, primaryKey + ":" + normalizedType);
        constraintMeta.addTable(tableName, primaryKey, List.of());
    }

    public boolean tableExists(String tableName) throws IOException {
        return tableName != null && meta.tableExists(tableName);
    }

    /**
     * @throws IllegalArgumentException when the table does not exist
     */
    public Table getTable(String tableName) throws IOException {

        if (!tableExists(tableName)) {
            throw new IllegalArgumentException("Table does not exist: " + tableName);
        }

        File tableFile = new File(tableDir, tableName);
        return new Table(tableFile, meta, tableName);
    }

    public List<String> getColumns(String tableName) throws IOException {
        return meta.getColumns(tableName);
    }

    public QueryService queries() {
        return queryService;
    }

    public MetaDataManager getMetaData() {
        return meta;
    }

    public List<String> getTableNames() throws IOException {
        return meta.getTableNames();
    }

    public ConstraintMetaManager getConstraintMeta() {
        return this.constraintMeta;
    }

    public List<String> getColumnTypes(String TableName) throws IOException {
        return meta.getColumnTypes(TableName);
    }

    public String getPrimaryKey(String tableName) throws IOException {
        return constraintMeta.getPrimaryKey(tableName);
    }

    public List<List<String>> getForeginKeys(String tableName) throws IOException {
        return constraintMeta.getForeginKeys(tableName);
    }

    /** Adds a column to the schema and an empty value to every existing row. */
    public void addColumn(String table, String column, String type) throws IOException {
        validateName("Column", column);
        String normalizedType = normalizeType(type);
        Table t = getTable(table);
        ensureColumnNameFree(table, column, null);
        t.addColumn(column, normalizedType);
    }

    public void addForeignKey(String table, String column, String refTable, String refColumn) throws IOException {
        constraintMeta.addForeignKey(table, column, refTable, refColumn);
    }

    public void removeTable(String tableName) throws IOException {

        getTable(tableName);

        meta.removeTable(tableName);
        constraintMeta.removeTable(tableName);

        File tableFile = new File(tableDir, tableName);

        var lock = Table.lockFor(tableFile).writeLock();
        lock.lock();
        try {
            if (tableFile.exists() && !tableFile.delete()) {
                throw new IOException("Failed to delete table file: " + tableName);
            }
        } finally {
            lock.unlock();
        }

        System.out.println("Table fully removed: " + tableName);
    }

    /** Removes a column from the schema, its constraints, and every row. */
    public void removeMetaColumn(String tableName, String column) throws IOException {
        Table t = getTable(tableName);
        String stored = null;
        for (String c : meta.getColumns(tableName)) {
            if (c.equalsIgnoreCase(column)) {
                stored = c;
            }
        }
        if (stored == null) {
            throw new IllegalArgumentException("Column not found: " + column);
        }
        String pk = getPrimaryKey(tableName);
        if (stored.equalsIgnoreCase(pk) || meta.getColumnIndex(tableName, stored) == 0) {
            throw new IllegalArgumentException("The primary key column cannot be removed");
        }
        t.dropColumn(stored);
        constraintMeta.removeColumn(tableName, stored);
    }

    public void renameColumn(String table, String oldCol, String newCol) throws IOException {
        getTable(table);
        validateName("Column", newCol);
        meta.getColumnIndex(table, oldCol);
        ensureColumnNameFree(table, newCol, oldCol);
        meta.renameColumn(table, oldCol, newCol);
        constraintMeta.renameColumn(table, oldCol, newCol);
    }


    public void renameTable(String oldTable, String newTable)
        throws IOException {

        getTable(oldTable);
        validateTableName(newTable);
        ensureTableNameFree(newTable, oldTable);

        File oldFile = new File(tableDir, oldTable);
        File newFile = new File(tableDir, newTable);

        var lock = Table.lockFor(oldFile).writeLock();
        lock.lock();
        try {
            if (oldFile.exists() && !oldFile.renameTo(newFile)) {
                throw new IOException("Failed to rename table file");
            }
        } finally {
            lock.unlock();
        }

        meta.renameTable(oldTable, newTable);

        constraintMeta.renameTable(oldTable, newTable);
    }

    public String getColumnType(String tableName, String col) throws IOException {
        return meta.getColumnType(tableName, col);
    }


}
