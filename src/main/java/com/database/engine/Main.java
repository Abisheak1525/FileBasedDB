package com.database.engine;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Scanner;

import com.database.engine.expression.AggregateSpec;
import com.database.engine.expression.AutoJoinBuilder;
import com.database.engine.expression.Condition;
import com.database.engine.expression.OrderBySpec;
import com.database.engine.expression.OrderBySpec.OrderColumn;
import com.database.engine.meta.ConstraintMetaManager;
import com.database.engine.model.Database;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;
import com.database.engine.model.Table;
import com.database.engine.plans.AnalyticsPlans;
import com.database.engine.plans.QueryPlan;
import com.database.engine.stage.AggregateStage;
import com.database.engine.stage.GroupByStage;
import com.database.engine.stage.HavingStage;
import com.database.engine.stage.JoinStage;
import com.database.engine.stage.OrderByStage;
import com.database.engine.stage.ProjectionStage;
import com.database.engine.stage.WhereStage;
import com.database.engine.util.DatabaseConfig;
import com.database.engine.util.TablePrinter;

public class Main {

    public static void main(String[] args) throws IOException{

        try (Scanner sc = new Scanner(System.in)) {

            Database db = new Database(DatabaseConfig.resolveDirectory());
            TablePrinter printer = new TablePrinter();

            boolean appRunning = true;

            while (appRunning) {

                System.out.println("\n1. Analytics Queries");
                System.out.println("2. Manual Queries");
                System.out.println("3. Exit");
                System.out.print("Choose option: ");

                int mainChoice = sc.nextInt();
                sc.nextLine();

                switch (mainChoice) {

                    case 1 ->
                        handleAnalytics(sc, db, printer);

                    case 2 ->
                        handleManualQuery(sc, db, printer);

                    case 3 ->
                        appRunning = false;

                    default ->
                        System.out.println("Invalid option");
                }
            }
        }
    }

    private static void handleAnalytics(Scanner sc, Database db, TablePrinter printer) throws IOException {

        boolean analyticsActive = true;

        while (analyticsActive) {

            System.out.println("\nAnalytics Queries:");
            System.out.println("1. Get the Total Salary given by a Specific Company");
            System.out.println("2. Which company Gives the Most Salary");
            System.out.println("3. AVG salary of the employee in Each company.");
            System.out.println("4. Which Company Spend maximum money in Specific Department");
            System.out.println("5. Which Department spends maximum money.");
            System.out.println("6. Back");
            System.out.print("Choose option: ");

            int choice = sc.nextInt();
            sc.nextLine();

            QueryPlan plan = null;
            int printLimit = -1;

            switch (choice) {

                case 1 -> {
                    System.out.println("Enter company Name");
                    String com = sc.nextLine();
                    plan = AnalyticsPlans.totalSalaryByCompany(db, com);
                }

                case 2 -> {
                    plan = AnalyticsPlans.companyWithHighestSalary(db);
                    printLimit = 1;
                }

                case 3 -> {
                    plan = AnalyticsPlans.avgSalaryPerCompany(db);
                }

                case 4 -> {
                    plan = AnalyticsPlans.companySpendMaximumMoneyInDepartment(db);
                    printLimit = 1;
                }
                case 5 -> {
                    plan = AnalyticsPlans.whichDepartmentSpendsMaximum(db);
                }

                case 6 ->
                    analyticsActive = false;
                    
                default ->
                    System.out.println("Invalid option");
            }

            if (plan != null) {
                QueryContext result = plan.execute(db);
                printer.printSchema(result.schema);

                if (printLimit > 0) {
                    printer.printRows(result.rows, printLimit);
                } else {
                    printer.printRows(result.rows);
                }
            }
        }
    }

    private static void handleManualQuery(Scanner sc, Database db, TablePrinter printer) throws IOException{

        boolean appRunning = true;

        while (appRunning) {
            System.out.println("\n1. Create Table");
            System.out.println("2. Use Existing Table");
            System.out.println("3. Exit");
            System.out.print("Choose option: ");

            int tableChoice = sc.nextInt();
            sc.nextLine();

            if (tableChoice == 3) {
                break;
            }

            System.out.print("Enter table name: ");
            String tableName = sc.nextLine();

            if (tableChoice == 1) {

                System.out.print("Enter schema (id:int;name:string;age:int): ");
                String schema = sc.nextLine();

                System.out.print("Enter PRIMARY KEY column: ");
                String pk = sc.nextLine();

                System.out.print("Enter FOREIGN KEYS (col->table.col, optional): ");
                String fk = sc.nextLine();

                db.createTable(tableName, schema, pk, fk);
            }

            Table table = db.getTable(tableName);
            boolean tableActive = true;

            while (tableActive) {
                System.out.println("\n1. Insert");
                System.out.println("2. Select");
                System.out.println("3. Update");
                System.out.println("4. Delete");
                System.out.println("5. Back");
                System.out.print("Choose option: ");

                int choice = sc.nextInt();
                sc.nextLine();

                switch (choice) {
                    case 1 ->
                        handleInsert(sc, table);

                    case 2 -> {
                        handleSelect(sc, db, table, printer);
                    }

                    case 3 ->
                        handleUpdate(sc, db, table);

                    case 4 ->
                        handleDelete(sc, db, table);

                    case 5 ->
                        tableActive = false;

                    default ->
                        System.out.println("Invalid option");
                }
            }
        }
    }

    private static void handleInsert(Scanner sc, Table table) throws IOException {
        System.out.println("Enter row data (; for multiple rows)");
        System.out.println("Example: 1|Abi|25;2|Hari|21");
        String data = sc.nextLine();
        table.insert(data);
    }

    private static void handleSelect(Scanner sc, Database db, Table baseTable, TablePrinter printer) throws IOException {
        // selects entire table
        QueryContext context = new QueryContext(baseTable.selectAll(),
                new ArrayList<>(db.getColumns(baseTable.getTableName())), baseTable.getTableName());
        
                // JOIN
        JoinStage joinStage = handleJoins(sc, db, baseTable, db.getConstraintMeta());
        context = joinStage.apply(context);
        
        // Where filter
        context = handleWhere(sc, db, context);
        
        // GROUP BY
        GroupByStage groupByStage = handleGroupBy(sc);
        context = groupByStage.apply(context);
        
        // AGGREGATION
        if (context.isGrouped()) {
            AggregateStage aggregateStage1 = handleAggregation(sc);
            context = aggregateStage1.apply(context);
            HavingStage havingStage = handleHaving(sc, db, context.schema);
            context = havingStage.apply(context);
        }
        
        ProjectionStage projectionStage = handleProjection(sc);
        context = projectionStage.apply(context);
        
        // ORDER BY
        OrderByStage orderByStage = handleOrderBy(sc, context.schema);
        context = orderByStage.apply(context);
        
        // int limit = 0;
        // Printing
        printer.printSchema(context.schema);
        printer.printRows(context.rows);
    }

    private static JoinStage handleJoins( Scanner sc, Database db,Table basTable, ConstraintMetaManager metaManager ) throws IOException {

        System.out.println("\nApply JOIN?");
        System.out.println("1. No");
        System.out.println("2. Yes (Auto Join)");

        int choice = sc.nextInt();
        sc.nextLine();

        if (choice == 1) {
            return new JoinStage();
        }

        System.out.println("Available tables:");
        for (String t : db.getTableNames()) {
            System.out.println(" - " + t);
        }

        System.out.print(
            "Enter tables to join (table1|table2|table3): "
        );

        List<String> tables = Arrays.asList(sc.nextLine().split("\\|"));

        String baseTableName = basTable.getTableName();

        if (!tables.contains(baseTableName)) {
            tables = new ArrayList<>(tables);
            tables.add(0, baseTableName);
        }

        return AutoJoinBuilder.build(
            db,
            metaManager.load(),
            tables
        );
    }

    private static ProjectionStage handleProjection(Scanner sc) {
        System.out.println("Select columns?");
        System.out.println("1. All");
        System.out.println("2. Custom");
        int choice = sc.nextInt();
        sc.nextLine();
        if (choice == 1) {
            return new ProjectionStage(null);
        }
        System.out.print("Enter columns (col1|col2): ");
        String input = sc.nextLine();
        List<String> cols = Row.fromLine(input).getValues();
        return new ProjectionStage(cols);
    }

    private static QueryContext handleWhere(Scanner sc, Database db, QueryContext context) throws IOException {
        System.out.println("\nApply WHERE?");
        System.out.println("1. No");
        System.out.println("2. Yes");
        int choice = sc.nextInt();
        sc.nextLine();
        if (choice == 1) {
            return context;
        }
        Condition condition = buildConditionFromUI(sc, db, context.schema);
        WhereStage whereStage = new WhereStage(condition);
        return whereStage.apply(context);
    }

    private static GroupByStage handleGroupBy(Scanner sc) {
        System.out.println("\nApply GROUP BY?");
        System.out.println("1. No");
        System.out.println("2. Yes");
        int choice = sc.nextInt();
        sc.nextLine();
        if (choice == 1) {
            return new GroupByStage(null);
        }
        System.out.println("!!!!");
        System.out.print("GROUP BY columns (col1|col2|col3):");
        List<String> groupCols = Arrays.asList(sc.nextLine().split("\\|"));
        return new GroupByStage(groupCols);
    }

    private static AggregateStage handleAggregation(Scanner sc) {
        System.out.println("""
                Choose aggregations:
                    1. COUNT
                    2. SUM
                    3. AVG
                    4. MAX
                    5. MIN
                    Example Enter: 2|3|4
                """);
        String input = sc.nextLine();
        List<String> choices = Arrays.asList(input.split("\\|"));
        boolean needsColumn = choices.stream().anyMatch(c -> !c.equals("1"));
        String column = null;
        
        if (needsColumn) {
            System.out.print("Aggregate column: ");
            column = sc.nextLine();
        }

        List<AggregateSpec> specs = new ArrayList<>();
        for (String ch : choices) {
            switch (ch) {
                case "1" ->
                    specs.add(new AggregateSpec(AggregateSpec.Type.COUNT, null));
                case "2" ->
                    specs.add(new AggregateSpec(AggregateSpec.Type.SUM, column));
                case "3" ->
                    specs.add(new AggregateSpec(AggregateSpec.Type.AVG, column));
                case "4" ->
                    specs.add(new AggregateSpec(AggregateSpec.Type.MAX, column));
                case "5" ->
                    specs.add(new AggregateSpec(AggregateSpec.Type.MIN, column));
            }
        }
        return new AggregateStage(specs);
    }

    private static HavingStage handleHaving(Scanner sc, Database db, List<String> schema) throws IOException {
        System.out.println("\nApply HAVING?");
        System.out.println("1. No");
        System.out.println("2. Yes");
        int choice = sc.nextInt();
        sc.nextLine();
        if (choice == 1) {
            return new HavingStage(null);
        }
        System.out.println("HAVING condition will be applied on aggregated result");
        Condition c = buildConditionFromUI(sc, db, schema);
        return new HavingStage(c);
    }

    private static OrderByStage handleOrderBy(Scanner sc, List<String> schema) {
        System.out.println("\nApply ORDER BY?");
        System.out.println("1. No");
        System.out.println("2. Yes");
        int choice = sc.nextInt();
        sc.nextLine();
        if (choice == 1) {
            return new OrderByStage(null);
        }
        System.out.println("Available columns:");
        for (String col : schema) {
            System.out.println(" - " + col);
        }
        System.out.print("Order by column: ");
        String column = sc.nextLine();
    
        List<OrderBySpec.OrderColumn> order = new ArrayList<>();
        for(String col : column.split("\\|")){
            System.out.println("Order by for " + col);
            System.out.println("1. ASC");
            System.out.println("2. DESC");
            int dir = sc.nextInt();
            sc.nextLine();
            boolean asc = (dir == 1);
            order.add(new OrderColumn(col, asc));
        }

        return new OrderByStage(
            new OrderBySpec(order)
        );
    }

    private static void handleUpdate(Scanner sc, Database db, Table table) throws IOException {
        System.out.println("1. Update by ID");
        System.out.println("2. Update by WHERE");

        int choice = sc.nextInt();
        sc.nextLine();

        if (choice == 1) {
            System.out.print("ID: ");
            int id = sc.nextInt();
            sc.nextLine();
            System.out.print("Columns: ");
            String cols = sc.nextLine();
            System.out.print("Values: ");
            String vals = sc.nextLine();
            table.updateById(id, cols, vals);
        } else {
            System.out.print("Update columns: ");
            String cols = sc.nextLine();
            System.out.print("New values: ");
            String vals = sc.nextLine();
            Condition c = buildConditionFromUI(sc, db, db.getColumns(table.getTableName()));
            table.updateWhere(c, cols, vals);
        }
    }

    private static void handleDelete(Scanner sc, Database db, Table table) throws IOException {
        System.out.println("1. Delete by ID");
        System.out.println("2. Delete by WHERE");

        int choice = sc.nextInt();
        sc.nextLine();

        if (choice == 1) {
            System.out.print("ID: ");
            table.deleteById(sc.nextInt());
            sc.nextLine();
        } else {
            Condition c = buildConditionFromUI(sc, db, db.getColumns(table.getTableName()));
            table.deleteWhere(c);
        }
    }

    private static Condition buildConditionFromUI(Scanner sc, Database db, List<String> schema) throws IOException {

        System.out.println("""
                Choose condition:
                1. Equals (String)
                2. Contains (String)
                3. Starts With (String)
                4. Ends With (String)
                5. Like (String)
                6. Equals (Number)
                7. Greater Than (Number)
                8. Less Than (Number)
                """);

        int type = sc.nextInt();
        sc.nextLine();

        System.out.print("Column: ");
        String col = sc.nextLine();

        Condition c;

        switch (type) {
            case 1 -> {
                System.out.print("Value: ");
                c = db.queries().equals(col, sc.nextLine(), schema);
            }
            case 2 -> {
                System.out.print("Value: ");
                c = db.queries().contains(col, sc.nextLine(), schema);
            }
            case 3 -> {
                System.out.print("Value: ");
                c = db.queries().startsWith(col, sc.nextLine(), schema);
            }
            case 4 -> {
                System.out.print("Value: ");
                c = db.queries().endsWith(col, sc.nextLine(), schema);
            }
            case 5 -> {
                System.out.print("Pattern: ");
                c = db.queries().like(col, sc.nextLine(), schema);
            }
            case 6 -> {
                System.out.print("Number: ");
                c = db.queries().numericEquals(col, sc.nextInt(), schema);
                sc.nextLine();
            }
            case 7 -> {
                System.out.print("Number: ");
                c = db.queries().greaterThan(col, sc.nextInt(), schema);
                sc.nextLine();
            }
            case 8 -> {
                System.out.print("Number: ");
                c = db.queries().lessThan(col, sc.nextInt(), schema);
                sc.nextLine();
            }
            default ->
                throw new IllegalArgumentException("Invalid condition");
        }

        System.out.println("Add AND / OR?");
        System.out.println("1. No");
        System.out.println("2. AND");
        System.out.println("3. OR");

        int logic = sc.nextInt();
        sc.nextLine();

        if (logic == 2 || logic == 3) {
            Condition right = buildConditionFromUI(sc, db, schema);
            return logic == 2 ? db.queries().and(c, right) : db.queries().or(c, right);
        }

        return c;
    }
}
 
// */