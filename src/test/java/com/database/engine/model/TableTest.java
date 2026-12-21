package com.database.engine.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TableTest {

    private static final int THREADS = 16;

    @TempDir
    Path dir;

    private Database db;
    private ExecutorService pool;

    @BeforeEach
    void setUp() throws IOException {
        db = new Database(dir.resolve("db").toString());
        db.createTable("person", "id:int;name:string;age:int", "id", "");
        pool = Executors.newFixedThreadPool(THREADS);
    }

    @AfterEach
    void tearDown() {
        pool.shutdownNow();
    }

    private Table table() throws IOException {
        return db.getTable("person");
    }

    private Path tableFile() {
        return dir.resolve("db").resolve("tables").resolve("person");
    }

    @Test
    void insertSelectUpdateDelete() throws IOException {
        assertTrue(table().insert("1|Abi|25;2|Hari|21"));

        table().updateById(2, "age", "22");
        assertEquals(List.of("1|Abi|25", "2|Hari|22"), lines());

        table().deleteById(1);
        assertEquals(List.of("2|Hari|22"), lines());

        assertTrue(table().insert("3|Kevin|30"));
        assertEquals(2, table().selectAll().size());

        table().deleteTable();
        assertEquals(0, table().selectAll().size());
    }

    @Test
    void insertRejectsNonIntegerForIntColumn() throws IOException {
        assertFalse(table().insert("1|Abi|notANumber"));
        assertEquals(List.of(), lines());
    }

    @Test
    void insertRejectsDuplicatePrimaryKey() throws IOException {
        assertTrue(table().insert("1|Abi|25"));
        assertFalse(table().insert("1|Other|30"));
        assertEquals(1, table().selectAll().size());
    }

    @Test
    void insertAfterFileWithoutTrailingNewlineDoesNotMergeRows() throws IOException {
        Files.writeString(tableFile(), "1|Abi|25");
        assertTrue(table().insert("2|Hari|21"));
        assertEquals(List.of("1|Abi|25", "2|Hari|21"), lines());
    }

    @Test
    void writesLeaveNoTempFilesBehind() throws IOException {
        table().insert("1|Abi|25");
        table().updateById(1, "age", "26");
        table().deleteById(1);
        try (Stream<Path> files = Files.list(tableFile().getParent())) {
            assertEquals(List.of("person"),
                    files.map(p -> p.getFileName().toString()).collect(Collectors.toList()));
        }
    }

    @Test
    void concurrentUpdatesOnDifferentRowsAreAllKept() throws Exception {
        int rows = 200;
        StringBuilder seed = new StringBuilder();
        for (int i = 1; i <= rows; i++) {
            if (i > 1) {
                seed.append(';');
            }
            seed.append(i).append("|name").append(i).append("|0");
        }
        assertTrue(table().insert(seed.toString()));

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 1; i <= rows; i++) {
            int id = i;
            tasks.add(() -> {
                table().updateById(id, "age", String.valueOf(id));
                return null;
            });
        }
        runAllAtOnce(tasks);

        List<Row> result = table().selectAll();
        assertEquals(rows, result.size());
        for (Row row : result) {
            assertEquals(row.get(0), row.get(2), "lost update for id " + row.get(0));
        }
    }

    @Test
    void concurrentInsertsWithDistinctIdsAreAllKept() throws Exception {
        int rows = 200;
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 1; i <= rows; i++) {
            int id = i;
            tasks.add(() -> table().insert(id + "|n" + id + "|1"));
        }
        for (Boolean ok : runAllAtOnce(tasks)) {
            assertTrue(ok);
        }

        Set<String> ids = new HashSet<>();
        for (Row row : table().selectAll()) {
            ids.add(row.get(0));
        }
        assertEquals(rows, ids.size());
    }

    @Test
    void concurrentInsertsWithSameIdCreateExactlyOneRow() throws Exception {
        List<Callable<Boolean>> tasks = new ArrayList<>();
        for (int i = 0; i < THREADS * 4; i++) {
            tasks.add(() -> table().insert("7|dup|1"));
        }
        long successes = runAllAtOnce(tasks).stream().filter(Boolean::booleanValue).count();

        assertEquals(1, successes);
        assertEquals(1, table().selectAll().size());
    }

    @Test
    void concurrentReadersAndWritersNeverSeeAPartialTable() throws Exception {
        int rows = 100;
        StringBuilder seed = new StringBuilder();
        for (int i = 1; i <= rows; i++) {
            if (i > 1) {
                seed.append(';');
            }
            seed.append(i).append("|n|0");
        }
        assertTrue(table().insert(seed.toString()));

        List<Callable<Integer>> tasks = new ArrayList<>();
        for (int i = 1; i <= rows; i++) {
            int id = i;
            tasks.add(() -> {
                table().updateById(id, "age", "1");
                return rows;
            });
            tasks.add(() -> table().selectAll().size());
        }
        for (Integer size : runAllAtOnce(tasks)) {
            assertEquals(rows, size);
        }
    }

    @Test
    void insertRowAllowsEmptyNonKeyValuesButNotAnEmptyKey() throws IOException {
        table().insertRow(List.of("1", "Abi", ""));
        assertEquals(List.of("1|Abi|"), lines());

        IllegalArgumentException e = org.junit.jupiter.api.Assertions.assertThrows(
                IllegalArgumentException.class, () -> table().insertRow(List.of("", "x", "1")));
        assertTrue(e.getMessage().contains("Primary key"));
    }

    @Test
    void valuesThatWouldBreakTheFileAreRejected() throws IOException {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> table().insertRow(List.of("1", "a|b", "1")));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> table().insertRow(List.of("1", "a\nb", "1")));

        table().insertRow(List.of("1", "Abi", "25"));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> table().updateById("1", java.util.Map.of("name", "x|y")));
        assertEquals(List.of("1|Abi|25"), lines());
    }

    @Test
    void updateAndDeleteByIdReportWhetherTheRowExists() throws IOException {
        table().insertRow(List.of("1", "Abi", "25"));

        assertTrue(table().updateById("1", java.util.Map.of("age", "26")));
        assertFalse(table().updateById("99", java.util.Map.of("age", "26")));
        assertFalse(table().deleteById("99"));
        assertTrue(table().deleteById("1"));
        assertEquals(List.of(), lines());
    }

    @Test
    void updateRejectsUnknownColumnsBadIntegersAndDuplicateKeys() throws IOException {
        table().insertRow(List.of("1", "Abi", "25"));
        table().insertRow(List.of("2", "Hari", "21"));

        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> table().updateById("1", java.util.Map.of("nope", "1")));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> table().updateById("1", java.util.Map.of("age", "old")));
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> table().updateById("1", java.util.Map.of("id", "2")));
        assertEquals(List.of("1|Abi|25", "2|Hari|21"), lines());
    }

    @Test
    void textPrimaryKeysCanBeUpdatedAndDeleted() throws IOException {
        db.createTable("code", "code", "string");
        db.addColumn("code", "label", "string");
        Table codes = db.getTable("code");
        codes.insertRow(List.of("A1", "first"));

        assertTrue(codes.updateById("A1", java.util.Map.of("label", "changed")));
        assertEquals("changed", codes.selectAll().get(0).get(1));
        assertTrue(codes.deleteById("A1"));
    }

    private <T> List<T> runAllAtOnce(List<Callable<T>> tasks) throws Exception {
        CountDownLatch start = new CountDownLatch(1);
        List<Future<T>> futures = new ArrayList<>();
        for (Callable<T> task : tasks) {
            futures.add(pool.submit(() -> {
                start.await();
                return task.call();
            }));
        }
        start.countDown();
        List<T> results = new ArrayList<>();
        for (Future<T> f : futures) {
            results.add(f.get(60, TimeUnit.SECONDS));
        }
        return results;
    }

    private List<String> lines() throws IOException {
        return Files.readAllLines(tableFile()).stream()
                .filter(l -> !l.isBlank())
                .collect(Collectors.toList());
    }
}
