package com.database.engine.plans;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.database.engine.model.Database;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;

/** The console's pre-built reports, run against a copy of the sample data in MyDatabase/. */
class AnalyticsPlansTest {

    @TempDir
    Path dir;

    private Database db;
    private Path root;

    @BeforeEach
    void setUp() throws IOException {
        root = dir.resolve("db");
        Path source = Path.of("MyDatabase");
        try (Stream<Path> files = Files.walk(source)) {
            for (Path p : (Iterable<Path>) files::iterator) {
                Path target = root.resolve(source.relativize(p).toString());
                if (Files.isDirectory(p)) {
                    Files.createDirectories(target);
                } else {
                    Files.copy(p, target);
                }
            }
        }
        db = new Database(root.toString());
    }

    /** Total salary per company computed straight from the files. */
    private Map<String, Long> expectedTotals() throws IOException {
        Map<String, String> companyName = new HashMap<>();
        for (String l : Files.readAllLines(root.resolve("tables/company"))) {
            if (!l.isBlank()) companyName.put(l.split("\\|")[0], l.split("\\|")[1]);
        }
        Map<String, String> deptCompany = new HashMap<>();
        for (String l : Files.readAllLines(root.resolve("tables/department"))) {
            if (!l.isBlank()) deptCompany.put(l.split("\\|")[0], l.split("\\|")[2]);
        }
        Map<String, Long> totals = new HashMap<>();
        for (String l : Files.readAllLines(root.resolve("tables/employee"))) {
            if (l.isBlank()) continue;
            String[] p = l.split("\\|");
            String company = companyName.get(deptCompany.get(p[3]));
            if (company != null) totals.merge(company, Long.parseLong(p[2]), Long::sum);
        }
        return totals;
    }

    @Test
    void everyPlanRuns() throws IOException {
        List<QueryPlan> plans = List.of(
                AnalyticsPlans.totalSalaryByCompany(db, "Infosys"),
                AnalyticsPlans.companyWithHighestSalary(db),
                AnalyticsPlans.avgSalaryPerCompany(db),
                AnalyticsPlans.companySpendMaximumMoneyInDepartment(db),
                AnalyticsPlans.whichDepartmentSpendsMaximum(db));
        for (QueryPlan plan : plans) {
            QueryContext result = plan.execute(db);
            assertFalse(result.rows.isEmpty());
        }
    }

    @Test
    void totalSalaryByCompanyMatchesTheData() throws IOException {
        QueryContext result = AnalyticsPlans.totalSalaryByCompany(db, "Infosys").execute(db);
        assertEquals(1, result.rows.size());
        Row row = result.rows.get(0);
        assertEquals("Infosys", row.get(0));
        assertEquals(String.valueOf(expectedTotals().get("Infosys")), row.get(1));
    }

    @Test
    void averageSalaryIsSortedDescending() throws IOException {
        QueryContext result = AnalyticsPlans.avgSalaryPerCompany(db).execute(db);
        double previous = Double.MAX_VALUE;
        for (Row row : result.rows) {
            double avg = Double.parseDouble(row.get(1));
            assertFalse(avg > previous, "not sorted descending");
            previous = avg;
        }
    }
}
