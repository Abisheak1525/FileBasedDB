package com.database.engine.model;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.database.engine.expression.Condition;
import com.database.engine.meta.MetaDataManager;

public class Table {

    private final File tableFile;
    private final MetaDataManager meta;
    private final String tableName; 

    public Table(File tableDir, MetaDataManager meta, String tableName) {
        this.tableFile = tableDir;
        this.meta = meta;
        this.tableName = tableName;
    }

    public String getTableName() {
        return tableName;
    }
    
    public boolean insert(String rowData) throws IOException{

        int columnCount = meta.getColumnCount(tableName);
        List<Row> rowList = new ArrayList<>();
        Set<String> batchPrimaryKeys = new HashSet<>();

        for (String rD : rowData.split(";")) {

            Row row = Row.fromLine(rD);

            if (row.getValues().size() != columnCount) {
                System.out.println("Column count mismatch");
                return false;
            }

            String id = row.get(0);

            if (!batchPrimaryKeys.add(id)) {
                System.out.println("Duplicate ID in batch: " + id);
                return false;
            }

            if (!isPrimaryKeyUnique(id)) {
                System.out.println("ID already exists: " + id);
                return false;
            }
            
            Row col = Row.fromLine(rD);
            List<String> columnTypes = meta.getColumnTypes(tableName);

            for (int i = 0; i < columnTypes.size(); i++) {

                String value = col.get(i);
                String type = columnTypes.get(i);

                if (type.equalsIgnoreCase("int")) {
                    try {
                        Integer.valueOf(value);
                    } catch (NumberFormatException e) {
                        System.out.println(
                            "Error: Column " + (i + 1) + " expects an Integer. Found: " + value
                        );
                    }
                }
            }

            rowList.add(row);
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(tableFile, true))) {
            for (Row row : rowList) {
                bw.newLine();
                bw.write(row.toLine());
            }
        }

        System.out.println("Data inserted");
        return true;
    }

    private boolean isPrimaryKeyUnique(String id) throws IOException {

        try (BufferedReader br = new BufferedReader(new FileReader(tableFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                Row parts = Row.fromLine(line);
                if (parts.get(0).equals(id)) {
                    return false;
                }
            }
        }
        return true;
    }


    public List<Row> selectAll() throws IOException {

        List<Row> rows = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(tableFile))) {
            String line;
            while ((line = br.readLine()) != null) {
                rows.add(Row.fromLine(line));
            }
        }
        
        return rows;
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
    
    public void updateById(int id, String columns, String newValues) throws IOException {
        
        Row columnsToUpdate = Row.fromLine(columns);
        Row valuesToUpdate  = Row.fromLine(newValues);
        
        if (columnsToUpdate.getLength() != valuesToUpdate.getLength()) {
            System.out.println("Update columns and values count mismatch");
            return;
        }

        Map<Integer, String> updateMap = new HashMap<>();
        
        for (int i = 0; i < columnsToUpdate.getLength(); i++) {
            int colIndex = meta.getColumnIndex(tableName, columnsToUpdate.get(i));
            if (colIndex == -1) {
                System.out.println("Column does not exist: " + columnsToUpdate.get(i));
                return;
            }
            updateMap.put(colIndex, valuesToUpdate.get(i));
        }

        File temp = new File(tableFile.getPath() + ".tmp");
        boolean updated = false;
        
        try (
            BufferedReader br = new BufferedReader(new FileReader(tableFile));
            BufferedWriter bw = new BufferedWriter(new FileWriter(temp))
        ) {
            String line;
            
            while ((line = br.readLine()) != null) {
                Row values = Row.fromLine(line);
                
                if (values.get(0).equals(String.valueOf(id))) {
                    for (Map.Entry<Integer, String> entry : updateMap.entrySet()) {
                        values.set(entry.getKey(), entry.getValue());
                    }
                    line = values.toLine();
                    updated = true;
                }
                bw.write(line);
                bw.newLine();
            }
        }
        
        if (updated) {
            tableFile.delete();
            temp.renameTo(tableFile);
            System.out.println("Row(s) updated");
        } else {
            temp.delete();
            System.out.println("Nothing to update");
        }
    }
   
    public void updateWhere(Condition condition, String updateColumns, String updateValues) throws IOException {

        Map<Integer, String> updateMap = buildUpdateMap(updateColumns, updateValues);

        File temp = new File(tableFile.getPath() + ".tmp");
        boolean updated = false;

        try (
            BufferedReader br = new BufferedReader(new FileReader(tableFile));
            BufferedWriter bw = new BufferedWriter(new FileWriter(temp))
        ) {
            String line;

            while ((line = br.readLine()) != null) {
                Row row = Row.fromLine(line);

                if (condition.matches(row)) {
                    for (Map.Entry<Integer, String> e : updateMap.entrySet()) {
                        row.set(e.getKey(), e.getValue());
                    }
                    updated = true;
                }

                bw.write(row.toLine());
                bw.newLine();

            }
        }

        if (updated) {
            tableFile.delete();
            temp.renameTo(tableFile);
            System.out.println("Row(s) updated");
        } else {
            temp.delete();
            System.out.println("Nothing to update");
        }
    }
    
    private Map<Integer, String> buildUpdateMap(String columns, String values) throws IOException {
        
        Row cols = Row.fromLine(columns);
        Row vals = Row.fromLine(values);
        
        if (cols.getLength() != vals.getLength()) {
            throw new IllegalArgumentException("Update columns and values count mismatch");
        }
        
        Map<Integer, String> updateMap = new HashMap<>();
        
        for (int i = 0; i < cols.getLength(); i++) {
            int colIndex = meta.getColumnIndex(this.tableName, cols.get(i));
            if (colIndex == -1) {
                throw new IllegalArgumentException("Column not found: " + cols.get(i));
            }
            updateMap.put(colIndex, vals.get(i));
        }
        
        return updateMap;
    }
    
    
    public void deleteById(int id) throws IOException {
        
        File temp = new File(tableFile.getPath() + ".tmp");
        boolean deleted = false;
        
        try (
            BufferedReader br = new BufferedReader(new FileReader(tableFile));
            BufferedWriter bw = new BufferedWriter(new FileWriter(temp))
        ) {
            String line;
            while ((line = br.readLine()) != null) {
                Row parts = Row.fromLine(line);
                if (parts.get(0).equals(String.valueOf(id))) {
                    deleted = true;
                } else {
                    bw.write(line);
                    bw.newLine();
                }
            }
        }
        
        if (deleted) {
            tableFile.delete();
            temp.renameTo(tableFile);
            System.out.println("Row deleted");
        } else {
            temp.delete();
            System.out.println("ID not found");
        }
    }
    
    public void deleteWhere(Condition condition) throws IOException{
        
        File temp = new File(tableFile.getPath() + ".tmp");
        boolean deleted = false;
        
        try (
            BufferedReader br = new BufferedReader(new FileReader(tableFile));
            BufferedWriter bw = new BufferedWriter(new FileWriter(temp))
        ) {
            String line;
            
            while ((line = br.readLine()) != null) {
                Row row = Row.fromLine(line);
                
                if (condition.matches(row)) {
                    deleted = true; 
                } else {
                    bw.write(line);
                    bw.newLine();
                }
            }
        }
        
        if (deleted) {
            tableFile.delete();
            temp.renameTo(tableFile);
            System.out.println("Row(s) deleted");
        } else {
            temp.delete();
            System.out.println("No matching records found");
        }
    }
    
    public void deleteTable() throws IOException{
        
        File temp = new File(tableFile.getPath() + ".tmp");
        temp.createNewFile();
        tableFile.delete();
        temp.renameTo(tableFile);
        System.out.println("Table deleted");
        
    }
}