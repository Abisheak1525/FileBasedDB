package com.database.engine.model;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import com.database.engine.expression.Condition;
import com.database.engine.meta.MetaDataManager;

/**
 * A table backed by one pipe-delimited text file. The first column is the
 * primary key.
 *
 * Thread safety: every Table instance that points at the same file shares one
 * read/write lock (see {@link #lockFor(File)}), so concurrent requests in the
 * same JVM cannot interleave a read-modify-write. Schema lookups happen inside
 * that lock too, so a column added or dropped concurrently cannot misalign a
 * row. Rewrites go to a uniquely named temp file that atomically replaces the
 * table file, and failures are raised as IOExceptions instead of being ignored.
 *
 * Empty values are stored as empty strings and behave like SQL NULL: allowed
 * in every column except the primary key, and skipped by aggregates.
 */
public class Table {

    private static final Map<String, ReentrantReadWriteLock> LOCKS = new ConcurrentHashMap<>();

    private final File tableFile;
    private final MetaDataManager meta;
    private final String tableName;
    private final ReentrantReadWriteLock lock;

    public Table(File tableDir, MetaDataManager meta, String tableName) {
        this.tableFile = tableDir;
        this.meta = meta;
        this.tableName = tableName;
        this.lock = lockFor(tableDir);
    }

    /** The lock shared by every user of the given table file in this JVM. */
    static ReentrantReadWriteLock lockFor(File file) {
        return LOCKS.computeIfAbsent(lockKey(file), k -> new ReentrantReadWriteLock());
    }

    private static String lockKey(File file) {
        try {
            return file.getCanonicalPath();
        } catch (IOException e) {
            return file.getAbsoluteFile().toPath().normalize().toString();
        }
    }

    public String getTableName() {
        return tableName;
    }

    // ---------------------------------------------------------------------
    // Insert
    // ---------------------------------------------------------------------

    /**
     * Console insert: rows separated by ';', values by '|'.
     * Prints the reason and returns false when the data is rejected.
     */
    public boolean insert(String rowData) throws IOException {
        List<Row> rows = new ArrayList<>();
        for (String rD : rowData.split(";")) {
            rows.add(Row.fromLine(rD));
        }
        try {
            insertRows(rows);
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
            return false;
        }
        System.out.println("Data inserted");
        return true;
    }

    /**
     * Inserts one row given in schema order.
     *
     * @throws IllegalArgumentException with a user-readable reason when the
     *         row is invalid or its primary key already exists
     */
    public void insertRow(List<String> values) throws IOException {
        List<String> trimmed = new ArrayList<>();
        for (String v : values) {
            trimmed.add(v == null ? "" : v.trim());
        }
        insertRows(List.of(new Row(trimmed)));
    }

    private void insertRows(List<Row> rows) throws IOException {
        lock.writeLock().lock();
        try {
            List<String> columns = meta.getColumns(tableName);
            List<String> types = meta.getColumnTypes(tableName);
            Set<String> batchIds = new HashSet<>();

            for (Row row : rows) {
                if (row.getLength() != columns.size()) {
                    throw new IllegalArgumentException("Column count mismatch: expected "
                            + columns.size() + " values but got " + row.getLength());
                }
                for (int i = 0; i < columns.size(); i++) {
                    validateValue(columns.get(i), types.get(i), row.get(i), i == 0);
                }
                if (!batchIds.add(row.get(0))) {
                    throw new IllegalArgumentException("Duplicate ID in batch: " + row.get(0));
                }
            }

            // Uniqueness check and append happen under the same lock, so two
            // concurrent inserts cannot both pass the check with the same id.
            Set<String> existingIds = existingIds();
            for (Row row : rows) {
                if (existingIds.contains(row.get(0))) {
                    throw new IllegalArgumentException("ID already exists: " + row.get(0));
                }
            }

            boolean needsSeparator = needsLeadingNewline();
            try (BufferedWriter bw = new BufferedWriter(
                    new FileWriter(tableFile, StandardCharsets.UTF_8, true))) {
                if (needsSeparator) {
                    bw.newLine();
                }
                for (Row row : rows) {
                    bw.write(row.toLine());
                    bw.newLine();
                }
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /**
     * Rejects values that would corrupt the file ('|' or line breaks), empty
     * primary keys, and non-integers in int columns. Empty is allowed elsewhere.
     */
    static void validateValue(String column, String type, String value, boolean primaryKey) {
        if (value == null) {
            value = "";
        }
        if (value.indexOf('|') >= 0 || value.indexOf('\n') >= 0 || value.indexOf('\r') >= 0) {
            throw new IllegalArgumentException(
                    "Value for column '" + column + "' cannot contain '|' or line breaks");
        }
        String v = value.trim();
        if (v.isEmpty()) {
            if (primaryKey) {
                throw new IllegalArgumentException("Primary key column '" + column + "' cannot be empty");
            }
            return;
        }
        if (type != null && type.equalsIgnoreCase("int")) {
            try {
                Integer.parseInt(v);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException(
                        "Column '" + column + "' expects an integer. Found: " + v);
            }
        }
    }

    private Set<String> existingIds() throws IOException {
        Set<String> ids = new HashSet<>();
        for (String line : readLines()) {
            ids.add(Row.fromLine(line).get(0));
        }
        return ids;
    }

    // ---------------------------------------------------------------------
    // Select
    // ---------------------------------------------------------------------

    /** All rows; rows shorter than the schema are padded with empty values. */
    public List<Row> selectAll() throws IOException {

        lock.readLock().lock();
        try {
            int columnCount = meta.getColumnCount(tableName);
            List<Row> rows = new ArrayList<>();
            for (String line : readLines()) {
                rows.add(padded(Row.fromLine(line), columnCount));
            }
            return rows;
        } finally {
            lock.readLock().unlock();
        }
    }

    private static Row padded(Row row, int columnCount) {
        while (row.getLength() < columnCount) {
            row.getValues().add("");
        }
        return row;
    }

    public List<Row> select(List<Row> rows, String columns) throws IOException {

        List<Row> result = new ArrayList<>();
        List<Integer> indexList = new ArrayList<>();

        for (String column : Row.fromLine(columns).getValues()) {
            int index = meta.getColumnIndex(tableName, column);
            if (index == -1) {
                System.out.println("Column not found: " + column);
                return result;
            }
            indexList.add(index);
        }

        for (Row row : rows) {

            if (row.getValues().size() <= Collections.max(indexList)) {
                continue;
            }

            StringBuilder sb = new StringBuilder();
            for (int idx : indexList) {
                sb.append(row.get(idx)).append("|");
            }
            sb.setLength(sb.length() - 1);

            result.add(Row.fromLine(sb.toString()));
        }

        return result;
    }

    public List<Row> selectWhere(Condition condition) throws IOException {
        List<Row> result = new ArrayList<>();

        for (Row row : selectAll()) {
            if (condition.matches(row)) {
                result.add(row);
            }
        }
        return result;
    }

    // ---------------------------------------------------------------------
    // Update
    // ---------------------------------------------------------------------

    /** Console update: columns and values are '|'-separated lists. */
    public void updateById(int id, String columns, String newValues) throws IOException {

        Row columnsToUpdate = Row.fromLine(columns);
        Row valuesToUpdate  = Row.fromLine(newValues);

        if (columnsToUpdate.getLength() != valuesToUpdate.getLength()) {
            System.out.println("Update columns and values count mismatch");
            return;
        }

        Map<String, String> changes = new LinkedHashMap<>();
        for (int i = 0; i < columnsToUpdate.getLength(); i++) {
            changes.put(columnsToUpdate.get(i), valuesToUpdate.get(i));
        }

        try {
            boolean updated = updateById(String.valueOf(id), changes);
            System.out.println(updated ? "Row(s) updated" : "Nothing to update");
        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
    }

    /**
     * Updates the row whose primary key (first column) equals {@code id}.
     *
     * @return false when no such row exists
     * @throws IllegalArgumentException for unknown columns, invalid values or
     *         a primary-key change that would duplicate another row's key
     */
    public boolean updateById(String id, Map<String, String> changes) throws IOException {

        lock.writeLock().lock();
        try {
            List<String> columns = meta.getColumns(tableName);
            List<String> types = meta.getColumnTypes(tableName);
            Map<Integer, String> updateMap = new HashMap<>();

            for (Map.Entry<String, String> change : changes.entrySet()) {
                int index = meta.getColumnIndex(tableName, change.getKey());
                String value = change.getValue() == null ? "" : change.getValue().trim();
                validateValue(columns.get(index), types.get(index), value, index == 0);
                updateMap.put(index, value);
            }

            String idText = id.trim();
            String newId = updateMap.get(0);
            if (newId != null && !newId.equals(idText) && existingIds().contains(newId)) {
                throw new IllegalArgumentException("ID already exists: " + newId);
            }

            int columnCount = columns.size();
            return rewriteRows(line -> {
                Row values = Row.fromLine(line);
                if (!values.get(0).equals(idText)) {
                    return line;
                }
                padded(values, columnCount);
                for (Map.Entry<Integer, String> entry : updateMap.entrySet()) {
                    values.set(entry.getKey(), entry.getValue());
                }
                return values.toLine();
            });
        } finally {
            lock.writeLock().unlock();
        }
    }

    public void updateWhere(Condition condition, String updateColumns, String updateValues) throws IOException {

        boolean updated;
        lock.writeLock().lock();
        try {
            Map<Integer, String> updateMap = buildUpdateMap(updateColumns, updateValues);
            if (updateMap.containsKey(0)) {
                throw new IllegalArgumentException(
                        "The primary key cannot be changed by an update with a condition; update by ID instead");
            }
            int columnCount = meta.getColumnCount(tableName);

            updated = rewriteRows(line -> {
                Row row = Row.fromLine(line);
                padded(row, columnCount);
                if (!condition.matches(row)) {
                    return line;
                }
                for (Map.Entry<Integer, String> e : updateMap.entrySet()) {
                    row.set(e.getKey(), e.getValue());
                }
                return row.toLine();
            });
        } finally {
            lock.writeLock().unlock();
        }

        System.out.println(updated ? "Row(s) updated" : "Nothing to update");
    }

    private Map<Integer, String> buildUpdateMap(String columns, String values) throws IOException {

        Row cols = Row.fromLine(columns);
        Row vals = Row.fromLine(values);

        if (cols.getLength() != vals.getLength()) {
            throw new IllegalArgumentException("Update columns and values count mismatch");
        }

        List<String> names = meta.getColumns(tableName);
        List<String> types = meta.getColumnTypes(tableName);
        Map<Integer, String> updateMap = new HashMap<>();

        for (int i = 0; i < cols.getLength(); i++) {
            int colIndex = meta.getColumnIndex(this.tableName, cols.get(i));
            validateValue(names.get(colIndex), types.get(colIndex), vals.get(i), colIndex == 0);
            updateMap.put(colIndex, vals.get(i));
        }

        return updateMap;
    }

    // ---------------------------------------------------------------------
    // Delete
    // ---------------------------------------------------------------------

    public boolean deleteById(int id) throws IOException {
        boolean deleted = deleteById(String.valueOf(id));
        System.out.println(deleted ? "Row deleted" : "ID not found");
        return deleted;
    }

    /** Deletes the row whose primary key equals {@code id}; false if not found. */
    public boolean deleteById(String id) throws IOException {
        String idText = id.trim();
        return rewriteRows(line -> Row.fromLine(line).get(0).equals(idText) ? null : line);
    }

    public void deleteWhere(Condition condition) throws IOException{

        boolean deleted;
        lock.writeLock().lock();
        try {
            int columnCount = meta.getColumnCount(tableName);
            deleted = rewriteRows(line -> condition.matches(padded(Row.fromLine(line), columnCount)) ? null : line);
        } finally {
            lock.writeLock().unlock();
        }

        System.out.println(deleted ? "Row(s) deleted" : "No matching records found");
    }

    public void deleteTable() throws IOException{

        lock.writeLock().lock();
        try {
            replaceFileContents(List.of());
        } finally {
            lock.writeLock().unlock();
        }
        System.out.println("Table deleted");
    }

    // ---------------------------------------------------------------------
    // Schema changes that must touch every row (called by Database)
    // ---------------------------------------------------------------------

    /** Adds the column to the schema and an empty value to every existing row. */
    void addColumn(String column, String type) throws IOException {
        lock.writeLock().lock();
        try {
            int oldCount = meta.getColumnCount(tableName);
            meta.addColumn(tableName, column, type);
            try {
                rewriteRows(line -> {
                    Row row = padded(Row.fromLine(line), oldCount);
                    row.getValues().add("");
                    return row.toLine();
                });
            } catch (IOException | RuntimeException e) {
                meta.removeColumn(tableName, column);
                throw e;
            }
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Removes the column's value from every row, then from the schema. */
    void dropColumn(String column) throws IOException {
        lock.writeLock().lock();
        try {
            int index = meta.getColumnIndex(tableName, column);
            rewriteRows(line -> {
                Row row = Row.fromLine(line);
                if (index < row.getLength()) {
                    row.getValues().remove(index);
                }
                return row.toLine();
            });
            meta.removeColumn(tableName, column);
        } finally {
            lock.writeLock().unlock();
        }
    }

    // ---------------------------------------------------------------------
    // File access helpers
    // ---------------------------------------------------------------------

    /** Maps one stored line to its new value; return null to drop the line. */
    @FunctionalInterface
    private interface LineRewriter {
        String apply(String line);
    }

    /**
     * Read-modify-write of the whole table under the write lock.
     * Returns true when at least one line changed (the file is then replaced).
     */
    private boolean rewriteRows(LineRewriter rewriter) throws IOException {
        lock.writeLock().lock();
        try {
            List<String> output = new ArrayList<>();
            boolean changed = false;

            for (String line : readLines()) {
                String result = rewriter.apply(line);
                if (result == null || !result.equals(line)) {
                    changed = true;
                }
                if (result != null) {
                    output.add(result);
                }
            }

            if (changed) {
                replaceFileContents(output);
            }
            return changed;
        } finally {
            lock.writeLock().unlock();
        }
    }

    /** Non-blank stored lines. Caller must hold the read or write lock. */
    private List<String> readLines() throws IOException {
        List<String> lines = new ArrayList<>();
        if (!tableFile.exists()) {
            return lines;
        }
        try (BufferedReader br = new BufferedReader(new FileReader(tableFile, StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                if (!line.isBlank()) {
                    lines.add(line);
                }
            }
        }
        return lines;
    }

    /** True when the file has content that does not end with a line break. */
    private boolean needsLeadingNewline() throws IOException {
        if (!tableFile.exists() || tableFile.length() == 0) {
            return false;
        }
        try (RandomAccessFile raf = new RandomAccessFile(tableFile, "r")) {
            raf.seek(raf.length() - 1);
            int last = raf.read();
            return last != '\n' && last != '\r';
        }
    }

    /**
     * Writes the lines to a uniquely named temp file next to the table and
     * atomically moves it over the table file. Caller must hold the write lock.
     */
    private void replaceFileContents(List<String> lines) throws IOException {
        Path target = tableFile.toPath();
        Path dir = target.toAbsolutePath().getParent();
        Path temp = Files.createTempFile(dir, tableName + "-", ".tmp");

        try {
            try (BufferedWriter bw = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                for (String line : lines) {
                    bw.write(line);
                    bw.newLine();
                }
            }

            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }
}
