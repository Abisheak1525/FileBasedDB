package com.database.engine.model;

import java.io.File;
import java.io.IOException;
import java.util.List;

import com.database.engine.meta.ConstraintMetaManager;
import com.database.engine.meta.MetaDataManager;
import com.database.engine.service.QueryService;

public class Database {

    private final File tableDir;
    private final MetaDataManager meta;
    private final QueryService queryService;
    private final ConstraintMetaManager constraintMeta;

    public Database(String dbName) throws IOException {

        File db = new File(dbName);
        db.mkdir();

        File metaDir = new File(db, "metadata");
        metaDir.mkdir();

        tableDir = new File(db, "tables");
        tableDir.mkdir();

        File tableMetaFile = new File(metaDir, "tables.meta");
        meta = new MetaDataManager(tableMetaFile);

        File constraintMetaFile = new File(metaDir, "constraints.meta");
        constraintMeta = new ConstraintMetaManager(constraintMetaFile);

        queryService = new QueryService(meta);
    }

    public void createTable(String tableName, String schema, String primaryKey, String foreignKeys) throws IOException {

        if (meta.tableExists(tableName)) {
            throw new IllegalArgumentException(
                    "Table Already Exists " + tableName);
        }

        // Create table data
        meta.addTable(tableName, schema);
        new File(tableDir, tableName).createNewFile();

        // Add table and primary
        constraintMeta.addTable(tableName);
        
        constraintMeta.addPrimaryKey(primaryKey);

        // Parse FK string: col->table.col,col->table.col and add FK
        if (foreignKeys != null && !foreignKeys.isBlank()) {

            String[] fks = foreignKeys.split(",");

            for (String fk : fks) {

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

                String refTable = ref[0].trim();
                String refColumn = ref[1].trim();

                constraintMeta.addForeignKey(column, refTable, refColumn);
            }
        }

        System.out.println("Table created with constraints");
    }
    
    public void createTable(String tableName, String primaryKey) throws IOException {
        if (meta.tableExists(tableName)) {
            throw new IllegalArgumentException(
                    "Table Already Exists " + tableName);
        }

        meta.addTable(tableName, primaryKey);
        new File(tableDir, tableName).createNewFile();
        constraintMeta.addTable(tableName);
        constraintMeta.addPrimaryKey(primaryKey);
    }

    public Table getTable(String tableName) throws IOException {

        System.out.println("Looking for table: " + tableName);

        if (!meta.tableExists(tableName)) {
            throw new RuntimeException("Table does not exist");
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
    

    public void addColumn(String table, String column, String type) throws IOException {
        meta.addTable(table, column, type);
    }

    public void addForeignKey(String table, String column, String refTable, String refColumn) throws IOException {
        constraintMeta.addForeignKey(table, column, refTable, refColumn);
    }

    public void removeTable(String tableName) throws IOException {

        meta.removeTable(tableName);
        constraintMeta.removeTable(tableName);

        File tableFile = new File(tableDir, tableName);

        if (tableFile.exists()) {
            if (!tableFile.delete()) {
                throw new IOException("Failed to delete table file: " + tableName);
            }
        }

        System.out.println("Table fully removed: " + tableName);
    }


    public void removeMetaColumn(String tableName, String column) throws IOException {
        meta.removeColumn(tableName, column);
        constraintMeta.removeColumn(tableName, column);
    }

    public void renameColumn(String table, String oldCol, String newCol) throws IOException {
        meta.renameColumn(table, oldCol, newCol);
        constraintMeta.renameColumn(table, oldCol, newCol);
    }


    public void renameTable(String oldTable, String newTable)
        throws IOException {

        File oldFile = new File(tableDir, oldTable);
        File newFile = new File(tableDir, newTable);

        if (!oldFile.renameTo(newFile)) {
            throw new IOException("Failed to rename table file");
        }

        meta.renameTable(oldTable, newTable);

        constraintMeta.renameTable(oldTable, newTable);
    }

    public String getColumnType(String tableName, String col) throws IOException {
        return meta.getColumnType(tableName, col);
    }


}