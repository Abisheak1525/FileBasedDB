package com.database.engine.meta;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ConstraintMetaManager {

    private final File file;

    public ConstraintMetaManager(File file) throws IOException {
        this.file = file;

        if (!file.exists()) {
            file.createNewFile();
        }
    }

    public void addTable(String tableName) throws IOException {
        writeLine("");
        writeLine("TABLE " + tableName);
    }

    public void addPrimaryKey(String column) throws IOException {
        writeLine("PK " + column);
    }

    public void addForeignKey(String column, String refTable, String refColumn) throws IOException {
        writeLine("FK " + column + " " + refTable + " " + refColumn);
    }

    private void writeLine(String line) throws IOException {
        Files.write(
                file.toPath(),
                (line + System.lineSeparator()).getBytes(),
                StandardOpenOption.APPEND);
    }

    @SuppressWarnings("null")
    public Map<String, TableConstraint> load() throws IOException {
        Map<String, TableConstraint> map = new HashMap<>();

        List<String> lines = Files.readAllLines(file.toPath());
        if (lines.isEmpty()) {
            return map;
        }

        TableConstraint current = null;

        for (String line : lines) {
            line = line.trim();
            if (line.isEmpty())
                continue;

            if (line.startsWith("TABLE")) {
                String table = line.split(" ")[1];
                current = new TableConstraint();
                current.table = table;
                map.put(table, current);
            } else if (line.startsWith("PK")) {
                current.primaryKey = line.split(" ")[1];
            } else if (line.startsWith("FK")) {
                String[] p = line.split(" ");
                ForeignKey fk = new ForeignKey();
                fk.column = p[1];
                fk.refTable = p[2];
                fk.refColumn = p[3];
                current.foreignKeys.add(fk);
            }
        }

        return map;
    }

    public String getPrimaryKey(String tableName) throws IOException {

        List<String> lines = Files.readAllLines(file.toPath());
        if (lines.isEmpty()) {
            return null;
        }

        boolean inTargetTable = false;

        for (String rawLine : lines) {

            String line = rawLine.trim();
            if (line.isEmpty())
                continue;

            if (line.startsWith("TABLE")) {
                String table = line.split(" ")[1];
                inTargetTable = table.equals(tableName);
                continue;
            }

            if (inTargetTable && line.startsWith("PK")) {
                return line.split(" ")[1];
            }

            if (inTargetTable && line.startsWith("TABLE")) {
                break;
            }
        }

        return null;
    }

    public List<List<String>> getForeginKeys(String tableName) throws IOException {

        List<List<String>> foreignKeys = new ArrayList<>();
        List<String> lines = Files.readAllLines(file.toPath());

        if (lines.isEmpty()) {
            return foreignKeys;
        }

        boolean inTargetTable = false;

        for (String rawLine : lines) {

            String line = rawLine.trim();
            if (line.isEmpty())
                continue;

            if (line.startsWith("TABLE")) {
                String table = line.split(" ")[1];
                inTargetTable = table.equals(tableName);
                continue;
            }

            if (inTargetTable && line.startsWith("FK")) {

                String[] parts = line.split(" ");

                if (parts.length == 4) {
                    List<String> fk = new ArrayList<>();
                    fk.add(parts[1]);
                    fk.add(parts[2]);
                    fk.add(parts[3]);

                    foreignKeys.add(fk);
                }
            }

            if (inTargetTable && line.startsWith("TABLE")) {
                break;
            }
        }

        return foreignKeys;
    }

    public void addForeignKey(String table, String column, String refTable, String refColumn) throws IOException {

        List<String> lines = new ArrayList<>();
        boolean insideTable = false;
        boolean tableFound = false;
        boolean fkExists = false;
        boolean fkInserted = false;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            String line;

            while ((line = br.readLine()) != null) {

                // Start of a TABLE block
                if (line.equalsIgnoreCase("TABLE " + table)) {
                    insideTable = true;
                    tableFound = true;
                    lines.add(line);
                    continue;
                }

                // Start of another TABLE → exit current block
                if (line.startsWith("TABLE ") && insideTable) {

                    if (!fkExists && !fkInserted) {
                        lines.add("FK " + column + " " + refTable + " " + refColumn);
                        fkInserted = true;
                    }

                    insideTable = false;

                    // NOW add the new TABLE line
                    lines.add(line);
                    continue;
                }


                // Inside the correct TABLE block
                if (insideTable) {
                    if (line.startsWith("FK ")) {
                        String[] parts = line.split("\\s+");
                        if (parts.length >= 4 && parts[1].equalsIgnoreCase(column)) {
                            fkExists = true;
                        }
                    }
                }

                lines.add(line);
            }
        }

        // End of file but still inside target table
        if (insideTable && !fkExists && !fkInserted) {
            lines.add("FK " + column + " " + refTable + " " + refColumn);
        }

        // Table not found → do nothing
        if (!tableFound || fkExists)
            return;

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, false))) {
            for (String l : lines) {
                bw.write(l);
                bw.newLine();
            }
        }
    }

    public void removeTable(String tableName) throws IOException {

        List<String> updatedLines = new ArrayList<>();

        boolean insideTargetTable = false;
        boolean tableFound = false;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {

            String line;

            while ((line = br.readLine()) != null) {

                String trimmed = line.trim();

                if (trimmed.startsWith("TABLE ")) {
                    String currentTable = trimmed.split("\\s+")[1];

                    if (currentTable.equalsIgnoreCase(tableName)) {
                        insideTargetTable = true;
                        tableFound = true;
                        continue;
                    } else {
                        insideTargetTable = false;
                    }
                }

                if (!insideTargetTable) {
                    updatedLines.add(line);
                }
            }
        }

        if (!tableFound) {
            return; 
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, false))) {
            for (String l : updatedLines) {
                bw.write(l);
                bw.newLine();
            }
        }

        System.out.println("Constraint metadata removed for table: " + tableName);
    }

    public void removeColumn(String tableName, String column) throws IOException {

        List<String> updatedLines = new ArrayList<>();
        boolean insideTable = false;

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {

            String line;

            while ((line = br.readLine()) != null) {

                String trimmed = line.trim();

                if (trimmed.startsWith("TABLE ")) {
                    String currentTable = trimmed.split("\\s+")[1];
                    insideTable = currentTable.equalsIgnoreCase(tableName);
                    updatedLines.add(line);
                    continue;
                }

                if (insideTable && trimmed.startsWith("FK ")) {

                    String[] parts = trimmed.split("\\s+");

                    if (parts.length >= 4 && parts[1].equalsIgnoreCase(column)) {
                        continue;
                    }
                }

                if (trimmed.startsWith("FK ")) {

                    String[] parts = trimmed.split("\\s+");

                    if (parts.length >= 4) {
                        String refTable = parts[2];
                        String refColumn = parts[3];

                        if (refTable.equalsIgnoreCase(tableName)
                                && refColumn.equalsIgnoreCase(column)) {
                            continue;
                        }
                    }
                }

                updatedLines.add(line);
            }
        }

        try (BufferedWriter bw = new BufferedWriter(new FileWriter(file, false))) {
            for (String l : updatedLines) {
                bw.write(l);
                bw.newLine();
            }
        }

        System.out.println("Constraint cleanup complete for column: " + column + " in table: " + tableName);

    }

    public void renameColumn(String tableName, String oldCol, String newCol) throws IOException {

        List<String> lines = Files.readAllLines(file.toPath());
        List<String> result = new ArrayList<>();
        boolean insideTable = false;

        for (String line : lines) {

            String trimmed = line.trim();

            if (trimmed.startsWith("TABLE ")) {
                String table = trimmed.split("\\s+")[1];
                insideTable = table.equalsIgnoreCase(tableName);
                result.add(line);
                continue;
            }

            if (insideTable && trimmed.startsWith("PK ")) {
                String pk = trimmed.split("\\s+")[1];
                if (pk.equalsIgnoreCase(oldCol)) {
                    result.add("PK " + newCol);
                    continue;
                }
            }

            if (insideTable && trimmed.startsWith("FK ")) {
                String[] p = trimmed.split("\\s+");

                if (p.length >= 4 && p[1].equalsIgnoreCase(oldCol)) {
                    result.add("FK " + newCol + " " + p[2] + " " + p[3]);
                    continue;
                }
            }

            if (trimmed.startsWith("FK ")) {
                String[] p = trimmed.split("\\s+");

                if (p.length >= 4 &&
                    p[2].equalsIgnoreCase(tableName) &&
                    p[3].equalsIgnoreCase(oldCol)) {

                    result.add("FK " + p[1] + " " + p[2] + " " + newCol);
                    continue;
                }
            }

            result.add(line);
        }

        Files.write(file.toPath(), result);
    }

    public void renameTable(String oldName, String newName)
        throws IOException {

        List<String> lines = Files.readAllLines(file.toPath());
        List<String> result = new ArrayList<>();

        for (String line : lines) {

            String trimmed = line.trim();

            if (trimmed.equalsIgnoreCase("TABLE " + oldName)) {
                result.add("TABLE " + newName);
                continue;
            }

            if (trimmed.startsWith("FK ")) {
                String[] p = trimmed.split("\\s+");

                if (p.length >= 4 && p[2].equalsIgnoreCase(oldName)) {
                    result.add("FK " + p[1] + " " + newName + " " + p[3]);
                    continue;
                }
            }

            result.add(line);
        }

        Files.write(file.toPath(), result);
    }


}
