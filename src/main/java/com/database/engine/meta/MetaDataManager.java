package com.database.engine.meta;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

public class MetaDataManager {
    private final File metadata;

    public MetaDataManager(File metadata) throws IOException {
        this.metadata = metadata;
        metadata.createNewFile();
    }

    public boolean tableExists(String tableName) throws IOException{
        try (BufferedReader br = new BufferedReader(new FileReader(metadata))){
            String line;
            while((line = br.readLine()) != null){
                if(line.startsWith(tableName + ">")){
                    return true;
                }
            }
        }
        return false;
    }
    
    public void addTable(String tname, String schema) throws IOException{
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(metadata, true))){
            bw.newLine();
            bw.append(tname + ">" + schema);
        }
    }
    
    public String getSchema(String schema) throws IOException{
        try (BufferedReader br = new BufferedReader(new FileReader(metadata))) {
            String line;
            while((line = br.readLine()) != null){
                String parts[] = line.split(">");
                if(parts[0].equals(schema)){
                    return parts[1];
                }
            }
        }
        return null;
    }

    public int getColumnIndex(String tableName, String columnName) throws IOException {
        List<String> columns = getColumns(tableName);

        for (int i = 0; i < columns.size(); i++) {
            if (columns.get(i).equalsIgnoreCase(columnName)) {
                return i;
            }
        }

        throw new IllegalArgumentException(
            "Column '" + columnName + "' not found in table " + tableName
        );
    }

    public int getColumnCount(String tableName) throws IOException {
        String schema = getSchema(tableName);
        return schema == null ? -1 : schema.split(";").length;
    }

    public List<String> getColumns(String tableName) throws IOException {

        String schema = getSchema(tableName);
        List<String> names = new ArrayList<>();

        for (String col : schema.split(";")) {
            names.add(col.split(":")[0]);
        }
        return names;
    }

    public List<String> getColumnTypes(String tableName) throws IOException {
        List<String> columnName = new ArrayList<>();
        for(String column : getSchema(tableName).split(";")){
            columnName.add(column.split(":")[1]);
        }
        return columnName;
    }

    public List<String> getTableNames() throws IOException {
        List<String> names = new ArrayList<>();
        try (BufferedReader br = new BufferedReader(new FileReader(metadata))) {
            String line;
            while((line = br.readLine()) != null){
                String parts[] = line.split(">");
                names.add(parts[0]);
            }
        }
        return names;
    }

    public String getColumnType(String table, String col) throws IOException {
        try (BufferedReader br = new BufferedReader(new FileReader(metadata))) {
            String line;
            while ((line = br.readLine()) != null) {
                String[] parts = line.split(">");
                if (parts.length != 2) continue;

                String tableName = parts[0];
                if (!tableName.equals(table)) continue;

                String[] columns = parts[1].split(";");

                for (String c : columns) {
                    if (c.isBlank()) continue;

                    String[] kv = c.split(":");
                    if (kv.length != 2) continue;

                    if (kv[0].equals(col)) {
                        br.close();
                        return kv[1].equalsIgnoreCase("string")
                            ? "STRING"
                            : "INTEGER";
                    }
                }
            }
        }
        return "STRING";
    }

    public void addTable(String table, String column, String type) throws IOException {

        List<String> lines = new ArrayList<>();
        boolean columnExists = false;

        try (BufferedReader br = new BufferedReader(new FileReader(metadata))) {
            String line;

            while ((line = br.readLine()) != null) {

                if (line.startsWith(table + ">")) {

                    String schema = line.substring(line.indexOf(">") + 1);

                    String[] cols = schema.split(";");
                    for (String c : cols) {
                        if (c.isBlank()) continue;

                        String colName = c.split(":")[0];
                        if (colName.equalsIgnoreCase(column)) {
                            columnExists = true;
                            break;
                        }
                    }

                    if (!columnExists) {
                        line = line + column + ":" + type.toLowerCase() + ";";
                    }
                }

                lines.add(line);
            }
        }

        if (columnExists) {
            return;
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(metadata, false))) {
            for (String l : lines) {
                bw.write(l);
                bw.newLine();
            }
        }
    }

    public void removeTable(String tableName) throws IOException {

        File tempFile = new File(metadata.getAbsolutePath() + ".tmp");

        try (
            BufferedReader br = new BufferedReader(new FileReader(metadata));
            BufferedWriter bw = new BufferedWriter(new FileWriter(tempFile))
        ) {
            String line;

            while ((line = br.readLine()) != null) {

                String[] parts = line.split(">");

                if (parts.length > 0 && parts[0].equals(tableName)) {
                    continue;
                }

                bw.write(line);
                bw.newLine();
            }
        }

        if (!metadata.delete()) {
            throw new IOException("Failed to delete original metadata file");
        }

        if (!tempFile.renameTo(metadata)) {
            throw new IOException("Failed to rename temp file");
        }

        System.out.println("Table removed: " + tableName);
    }

    public void removeColumn(String tableName, String column) throws IOException {

        List<String> updatedLines = new ArrayList<>();

        try (BufferedReader br = new BufferedReader(new FileReader(metadata))) {

            String line;

            while ((line = br.readLine()) != null) {

                String[] parts = line.split(">");

                if (parts.length != 2) {
                    updatedLines.add(line);
                    continue;
                }

                String currentTable = parts[0];

                if (!currentTable.equals(tableName)) {
                    updatedLines.add(line);
                    continue;
                }

                // ----- TARGET TABLE -----
                String[] columns = parts[1].split(";");

                StringBuilder newSchema = new StringBuilder();

                for (String colDef : columns) {

                    if (colDef.isBlank()) continue;

                    String[] kv = colDef.split(":");
                    if (kv.length != 2) continue;

                    String colName = kv[0];

                    if (colName.equals(column)) {
                        continue;
                    }

                    newSchema.append(colName)
                            .append(":")
                            .append(kv[1])
                            .append(";");
                }

                if (newSchema.length() > 0 && newSchema.charAt(newSchema.length() - 1) == ';') {
                    newSchema.deleteCharAt(newSchema.length() - 1);
                }

                updatedLines.add(currentTable + ">" + newSchema.toString());
            }
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(metadata, false))) {
            for (String l : updatedLines) {
                bw.write(l);
                bw.newLine();
            }
        }

        System.out.println("Column removed: " + column + " from table: " + tableName);
    }

    public void renameColumn(String tableName, String oldCol, String newCol) throws IOException {

        List<String> lines = Files.readAllLines(metadata.toPath());
        List<String> result = new ArrayList<>();

        for (String line : lines) {

            String[] parts = line.split(">");

            if (parts.length != 2 || !parts[0].equals(tableName)) {
                result.add(line);
                continue;
            }

            String[] cols = parts[1].split(";");
            StringBuilder sb = new StringBuilder();

            for (String c : cols) {

                if (c.startsWith(oldCol + ":")) {
                    String type = c.split(":")[1];
                    sb.append(newCol).append(":").append(type).append(";");
                } else {
                    sb.append(c).append(";");
                }
            }

            if (sb.length() > 0) sb.deleteCharAt(sb.length() - 1);

            result.add(tableName + ">" + sb);
        }

        Files.write(metadata.toPath(), result);
    }

    public void renameTable(String oldName, String newName)
        throws IOException {

        List<String> lines = Files.readAllLines(metadata.toPath());
        List<String> result = new ArrayList<>();

        for (String line : lines) {

            String[] parts = line.split(">");

            if (parts.length == 2 && parts[0].equals(oldName)) {
                result.add(newName + ">" + parts[1]);
            } else {
                result.add(line);
            }
        }

        Files.write(metadata.toPath(), result);
    }


}
