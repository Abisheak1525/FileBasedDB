package com.database.web.report.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.database.engine.expression.AggregateSpec;
import com.database.engine.expression.AutoJoinBuilder;
import com.database.engine.expression.Condition;
import com.database.engine.expression.JoinSpec;
import com.database.engine.expression.OrderBySpec;
import com.database.engine.expression.conditions.EqualsJoinCondition;
import com.database.engine.meta.ConstraintMetaManager;
import com.database.engine.model.ColumnResolver;
import com.database.engine.model.Database;
import com.database.engine.model.GroupKey;
import com.database.engine.model.QueryContext;
import com.database.engine.model.Row;
import com.database.engine.plans.QueryPlan;
import com.database.engine.stage.AggregateStage;
import com.database.engine.stage.GroupByStage;
import com.database.engine.stage.HavingStage;
import com.database.engine.stage.JoinStage;
import com.database.engine.stage.OrderByStage;
import com.database.engine.stage.WhereStage;
import com.database.engine.util.DatabaseHolder;
import com.database.web.report.ConditionBuilder;
import com.database.web.report.MeasureMapper;
import com.database.web.report.WebQueryRequest;
import com.database.web.report.model.FilterScope;
import com.database.web.report.model.dto.DimensionDTO;
import com.database.web.report.model.dto.FilterDTO;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/query")
public class QueryServlet extends HttpServlet {

    private Database db;
    private ObjectMapper mapper;

    @Override
    public void init() throws ServletException {

        this.db = DatabaseHolder.getDB();
        this.mapper = new ObjectMapper();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");

        WebQueryRequest query;
        try {
            query = mapper.readValue(req.getInputStream(), WebQueryRequest.class);
        } catch (IOException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{ \"error\": \"Invalid JSON request\" }");
            return;
        }

        if (query.getBaseTable() == null || query.getBaseTable().isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{ \"error\": \"Base table is required\" }");
            return;
        }

        // ---------- PLAN (FROM + JOIN ONLY) ----------
        QueryPlan plan = new QueryPlan().from(query.getBaseTable());

        Set<String> tables = new LinkedHashSet<>(query.getTables());
        if (tables.size() > 1) {

            ConstraintMetaManager meta = db.getConstraintMeta();
            
            JoinStage joinStage =
                AutoJoinBuilder.build(
                    db,
                    meta.load(),
                    new ArrayList<>(tables)
                );

            plan.addStage(joinStage);
        }


        // ---------- EXECUTE JOIN ----------
        QueryContext ctx = plan.execute(db);

        // ---------- WHERE ----------
        List<FilterDTO> whereFilters = query.getFilters()
                .stream()
                .filter(f -> f.getScope() == FilterScope.WHERE)
                .toList();

        if (!whereFilters.isEmpty()) {
            Condition whereCondition = ConditionBuilder.fromFilters(whereFilters, db, ctx.schema);

            if (whereCondition != null) {
                ctx = new WhereStage(whereCondition).apply(ctx);
            }
        }

        // ---------- GROUP BY ----------
        List<String> groupByCols = extractGroupByColumns(query);
        boolean hasGroupBy = groupByCols != null && !groupByCols.isEmpty();

        if (hasGroupBy) {
            ctx = new GroupByStage(groupByCols).apply(ctx);
        }

        // ---------- AGGREGATE ----------
        boolean hasMeasures = query.getMeasures() != null && !query.getMeasures().isEmpty();

        if (hasMeasures) {
            List<AggregateSpec> specs = MeasureMapper.toAggregateSpecs(
                    query.getMeasures(),
                    query.getBaseTable());
            ctx = new AggregateStage(specs).apply(ctx);
        }

        // ---------- HAVING ----------
        List<FilterDTO> havingFilters = query.getFilters()
                .stream()
                .filter(f -> f.getScope() == FilterScope.HAVING)
                .toList();

        if (!havingFilters.isEmpty()) {
            Condition havingCondition = ConditionBuilder.fromFilters(havingFilters, db, ctx.schema);

            if (havingCondition != null) {
                ctx = new HavingStage(havingCondition).apply(ctx);
            }
        }

        // ---------- AUTO ORDER BY (ONLY IF GROUPED) ----------

        if (hasGroupBy && hasMeasures) {

            // Order by FIRST aggregate, DESC
            List<DimensionDTO> dims = query.getDimensions();

            if (dims != null && !dims.isEmpty()) {

                List<OrderBySpec.OrderColumn> cols = new ArrayList<>();

                for (DimensionDTO d : dims) {
                    cols.add(
                        new OrderBySpec.OrderColumn(d.getColumn(), true)
                    );
                }

                OrderBySpec orderBy = new OrderBySpec(cols);

                ctx = new OrderByStage(orderBy).apply(ctx);
            }
        }



        // ---------- RESPONSE ----------
        writeFinalResult(resp, ctx);
    }

    private void writeFinalResult(HttpServletResponse resp, QueryContext ctx)
            throws IOException {

        if (ctx.rows == null && ctx.groupedRows != null) {

            List<Row> rows = new ArrayList<>();

            for (GroupKey key : ctx.groupedRows.keySet()) {
                rows.add(new Row(key.values()));
            }

            ctx = new QueryContext(
                    rows,
                    ctx.schema);
        }

        StringBuilder sb = new StringBuilder();
        sb.append("{\n");

        // schema
        sb.append("\"schema\":[");

        for (int i = 0; i < ctx.schema.size(); i++) {
            sb.append("\"").append(ctx.schema.get(i)).append("\"");
            if (i < ctx.schema.size() - 1)
                sb.append(",");
        }

        sb.append("],");

        // rows
        sb.append("\"rows\":[");

        for (int i = 0; i < ctx.rows.size(); i++) {
            List<String> values = ctx.rows.get(i).getValues();
            sb.append("[");

            for (int j = 0; j < values.size(); j++) {
                String v = values.get(j);

                if (v.matches("-?\\d+(\\.\\d+)?")) {
                    sb.append(v);
                } else {
                    sb.append("\"").append(v).append("\"");
                }

                if (j < values.size() - 1)
                    sb.append(",");
            }

            sb.append("]");
            if (i < ctx.rows.size() - 1)
                sb.append(",");
        }

        sb.append("],");

        // meta
        sb.append("  \"meta\": {\n");
        sb.append("    \"rowCount\": ").append(ctx.rows.size()).append("\n");
        sb.append("  }\n");

        sb.append("}");

        resp.getWriter().write(sb.toString());
    }

    private List<String> extractGroupByColumns(WebQueryRequest query) {

        if (query.getDimensions() == null)
            return null;

        String table = query.getBaseTable();

        return query.getDimensions()
                .stream()
                .map(d -> d.getColumn())
                .filter(col -> col != null && !col.isBlank())
                .map(col -> col.contains(".") ? col : table + "." + col)
                .toList();
    }

    public static JoinStage joinStageBuilder(Database db, String baseTable, Set<String> requiredTables)
            throws IOException {

        JoinStage joinStage = new JoinStage();
        String current = baseTable;

        // ---------- employee → department ----------
        if (current.equals("employee") && requiredTables.contains("department")) {

            // LEFT schema (employee.*)
            List<String> employeeSchema = QueryContext.AddUniqueSchema(
                    db.getColumns("employee"),
                    "employee");

            int empDeptIdx = ColumnResolver.resolve(
                    employeeSchema,
                    "employee.dept_id");

            // RIGHT schema (department.*)
            List<String> departmentSchema = QueryContext.AddUniqueSchema(
                    db.getColumns("department"),
                    "department");

            int deptIdIdx = ColumnResolver.resolve(
                    departmentSchema,
                    "department.id");

            joinStage.addJoin(
                    new JoinSpec(
                            2,
                            db.getTable("department").selectAll(),
                            db.getColumns("department"),
                            new EqualsJoinCondition(empDeptIdx, deptIdIdx),
                            "department"));

            current = "department";
        }

        // ---------- department → company ----------
        if (current.equals("department") && requiredTables.contains("company")) {

            List<String> afterDeptSchema = new ArrayList<>();
            afterDeptSchema.addAll(
                    QueryContext.AddUniqueSchema(
                            db.getColumns("employee"),
                            "employee"));
            afterDeptSchema.addAll(
                    QueryContext.AddUniqueSchema(
                            db.getColumns("department"),
                            "department"));

            int deptCompanyIdx = ColumnResolver.resolve(
                    afterDeptSchema,
                    "department.company_id");

            List<String> companySchema = QueryContext.AddUniqueSchema(
                    db.getColumns("company"),
                    "company");

            int companyIdIdx = ColumnResolver.resolve(
                    companySchema,
                    "company.id");

            joinStage.addJoin(
                    new JoinSpec(
                            2,
                            db.getTable("company").selectAll(),
                            db.getColumns("company"),
                            new EqualsJoinCondition(deptCompanyIdx, companyIdIdx),
                            "company"));
        }

        return joinStage;
    }
}


/*
POST
{
    "baseTable": "employee",
    "tables": ["employee", "department"],
    "measures": [
        {
            "type": "SUM",
            "column": "employee.salary",
            "alias": "sum_employee.salary"
        }
    ],
    "dimensions": [
        { "column": "department.name" }
    ],
    "filters": [
        {
            "column": "department.name",
            "operator": "EQ",
            "value": "HR",
            "scope": "WHERE"
        },
        {
            "column": "sum_employee.salary",
            "operator": "GT",
            "value": "50000",
            "scope": "HAVING"
        }
    ]
}


RESPONSE
{
  "schema": [
    "department.name",
    "sum_employee.salary"
  ],
  "rows": [
    ["HR", "163000"],
    ["IT", "142000"]
  ]
}
*/
