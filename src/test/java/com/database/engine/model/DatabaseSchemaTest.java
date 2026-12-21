package com.database.engine.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Schema (Meta tab) operations: tables.meta, constraints.meta and the data files together. */
class DatabaseSchemaTest {

    @TempDir
    Path dir;

    private Path root;
    private Database db;

    @BeforeEach
    void setUp() throws IOException {
        root = dir.resolve("db");
        Files.createDirectories(root.resolve("metadata"));
        Files.createDirectories(root.resolve("tables"));
        // Same shape as the real files: CRLF, a trailing ';' on some lines.
        Files.writeString(root.resolve("metadata/tables.meta"),
                "employee>id:int;name:string;salary:int;dept_id:int\r\n"
                + "department>id:int;name:string;\r\n");
        Files.writeString(root.resolve("metadata/constraints.meta"),
                "TABLE employee\r\nPK id\r\nFK dept_id department id\r\n"
                + "TABLE department\r\nPK id\r\n");
        Files.writeString(root.resolve("tables/employee"), "1|Abi|35000|1\r\n2|Hari|40000|2\r\n");
        Files.writeString(root.resolve("tables/department"), "1|HR\r\n2|IT\r\n");
        db = new Database(root.toString());
    }

    private List<String> metaLines() throws IOException {
        return Files.readAllLines(root.resolve("metadata/tables.meta"));
    }

    private List<String> constraintLines() throws IOException {
        return Files.readAllLines(root.resolve("metadata/constraints.meta"));
    }

    private List<String> dataLines(String table) throws IOException {
        return Files.readAllLines(root.resolve("tables").resolve(table));
    }

    // ---------------------------------------------------------------- create table

    @Test
    void createTableAddsNoBlankLineAndNoNamelessTable() throws IOException {
        db.createTable("interns", "intern_id", "int");

        assertEquals(List.of("employee", "department", "interns"), db.getTableNames());
        for (String line : metaLines()) {
            assertFalse(line.isBlank(), "blank line in tables.meta");
        }
        for (String line : constraintLines()) {
            assertFalse(line.isBlank(), "blank line in constraints.meta");
        }
        assertEquals("interns>intern_id:int", metaLines().get(2));
    }

    @Test
    void createTableStoresPrimaryKeyWithoutItsType() throws IOException {
        db.createTable("interns", "intern_id", "int");
        assertEquals("intern_id", db.getPrimaryKey("interns"));
        assertTrue(Files.exists(root.resolve("tables/interns")));
    }

    @Test
    void createTableRejectsBadNamesTypesAndDuplicates() {
        assertThrows(IllegalArgumentException.class, () -> db.createTable("Employee", "id", "int"),
                "same name in another letter case is the same file on Windows");
        assertThrows(IllegalArgumentException.class, () -> db.createTable("con", "id", "int"));
        assertThrows(IllegalArgumentException.class, () -> db.createTable("../evil", "id", "int"));
        assertThrows(IllegalArgumentException.class, () -> db.createTable("a b", "id", "int"));
        assertThrows(IllegalArgumentException.class, () -> db.createTable("t", "id", "varchar"));
        assertThrows(IllegalArgumentException.class, () -> db.createTable("t", "id:int", "int"));
    }

    @Test
    void consoleCreateTableKeepsWorking() throws IOException {
        db.createTable("project", "id:int;title:string;dept_id:int;", "id", "dept_id->department.id");
        assertEquals(List.of("id", "title", "dept_id"), db.getColumns("project"));
        assertEquals("id", db.getPrimaryKey("project"));
        assertEquals(List.of(List.of("dept_id", "department", "id")), db.getForeginKeys("project"));
    }

    // ---------------------------------------------------------------- add column

    @Test
    void addColumnWhenSchemaHasNoTrailingSemicolon() throws IOException {
        db.addColumn("employee", "bonus", "int");

        assertEquals(List.of("id", "name", "salary", "dept_id", "bonus"), db.getColumns("employee"));
        assertEquals(List.of("int", "string", "int", "int", "int"), db.getColumnTypes("employee"));
        assertEquals("employee>id:int;name:string;salary:int;dept_id:int;bonus:int", metaLines().get(0));
    }

    @Test
    void addColumnToNewTableCreatesASeparateColumn() throws IOException {
        db.createTable("interns", "intern_id", "int");
        db.addColumn("interns", "name", "string");
        db.addColumn("interns", "age", "int");

        assertEquals(List.of("intern_id", "name", "age"), db.getColumns("interns"));
        assertEquals(List.of("int", "string", "int"), db.getColumnTypes("interns"));
    }

    @Test
    void addColumnAddsAnEmptyValueToExistingRows() throws IOException {
        db.addColumn("employee", "bonus", "int");

        assertEquals(List.of("1|Abi|35000|1|", "2|Hari|40000|2|"), dataLines("employee"));
        Row first = db.getTable("employee").selectAll().get(0);
        assertEquals(5, first.getLength());
        assertEquals("", first.get(4));

        db.getTable("employee").updateById("1", java.util.Map.of("bonus", "500"));
        assertEquals("1|Abi|35000|1|500", dataLines("employee").get(0));
    }

    @Test
    void addColumnRejectsDuplicatesInvalidNamesAndTypes() {
        assertThrows(IllegalArgumentException.class, () -> db.addColumn("employee", "NAME", "string"));
        assertThrows(IllegalArgumentException.class, () -> db.addColumn("employee", "a;b", "string"));
        assertThrows(IllegalArgumentException.class, () -> db.addColumn("employee", "a:b", "string"));
        assertThrows(IllegalArgumentException.class, () -> db.addColumn("employee", "x", "date"));
        assertThrows(IllegalArgumentException.class, () -> db.addColumn("missing", "x", "int"));
    }

    // ---------------------------------------------------------------- remove column

    @Test
    void removeColumnRemovesValuesFromEveryRow() throws IOException {
        db.removeMetaColumn("employee", "salary");

        assertEquals(List.of("id", "name", "dept_id"), db.getColumns("employee"));
        assertEquals(List.of("1|Abi|1", "2|Hari|2"), dataLines("employee"));
    }

    @Test
    void removeColumnDropsItsForeignKeys() throws IOException {
        db.removeMetaColumn("employee", "dept_id");
        assertEquals(List.of(), db.getForeginKeys("employee"));
    }

    @Test
    void primaryKeyCannotBeRemoved() {
        assertThrows(IllegalArgumentException.class, () -> db.removeMetaColumn("employee", "id"));
    }

    // ---------------------------------------------------------------- rename

    @Test
    void renameColumnUpdatesSchemaAndForeignKeys() throws IOException {
        db.renameColumn("department", "id", "dept_no");

        assertEquals(List.of("dept_no", "name"), db.getColumns("department"));
        assertEquals("dept_no", db.getPrimaryKey("department"));
        assertEquals(List.of(List.of("dept_id", "department", "dept_no")), db.getForeginKeys("employee"));
    }

    @Test
    void renameColumnRejectsExistingAndInvalidNames() {
        assertThrows(IllegalArgumentException.class, () -> db.renameColumn("employee", "name", "salary"));
        assertThrows(IllegalArgumentException.class, () -> db.renameColumn("employee", "name", "full name"));
        assertThrows(IllegalArgumentException.class, () -> db.renameColumn("employee", "nope", "x"));
    }

    @Test
    void renameTableMovesDataAndUpdatesReferences() throws IOException {
        db.renameTable("department", "dept");

        assertEquals(List.of("employee", "dept"), db.getTableNames());
        assertTrue(Files.exists(root.resolve("tables/dept")));
        assertFalse(Files.exists(root.resolve("tables/department")));
        assertEquals(List.of(List.of("dept_id", "dept", "id")), db.getForeginKeys("employee"));
        assertEquals(2, db.getTable("dept").selectAll().size());
    }

    @Test
    void renameTableRejectsExistingReservedAndInvalidNames() {
        assertThrows(IllegalArgumentException.class, () -> db.renameTable("department", "EMPLOYEE"));
        assertThrows(IllegalArgumentException.class, () -> db.renameTable("department", "nul"));
        assertThrows(IllegalArgumentException.class, () -> db.renameTable("department", "..\\x"));
    }

    // ---------------------------------------------------------------- remove table

    @Test
    void removeTableDeletesFileAndReferencingForeignKeys() throws IOException {
        db.removeTable("department");

        assertEquals(List.of("employee"), db.getTableNames());
        assertFalse(Files.exists(root.resolve("tables/department")));
        assertEquals(List.of(), db.getForeginKeys("employee"));
        assertNull(db.getPrimaryKey("department"));
    }

    @Test
    void unknownTableGivesAClearError() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> db.getTable("nope"));
        assertTrue(e.getMessage().contains("nope"));
    }

    // ---------------------------------------------------------------- legacy files

    @Test
    void filesWithBlankLinesFromOlderVersionsAreRead() throws IOException {
        Files.writeString(root.resolve("metadata/tables.meta"),
                "employee>id:int;name:string;salary:int;dept_id:int\r\n\r\n"
                + "department>id:int;name:string;\r\n\r\n");
        Files.writeString(root.resolve("metadata/constraints.meta"),
                "TABLE employee\r\nPK id\r\n\r\nTABLE department\r\nPK id\r\n");

        assertEquals(List.of("employee", "department"), db.getTableNames());
        assertEquals("id", db.getPrimaryKey("department"));

        db.createTable("x", "id", "string");
        for (String line : metaLines()) {
            assertFalse(line.isBlank());
        }
    }
}
