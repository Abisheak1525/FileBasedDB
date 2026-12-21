package com.database.web.data.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.database.engine.model.Database;
import com.database.engine.model.Row;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.database.web.Json;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
GET /data?table=employee

{
    "schema": ["id", "name", "salary", "dept_id"],
    "types":  ["int", "string", "int", "int"],
    "pk": "id",
    "rows": [ ["1", "Abi", "45000", "1"], ... ]
}
*/
@WebServlet("/data")
public class DataReadServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() {
        this.db = DatabaseHolder.getDB();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        String tableName = Json.required(req.getParameter("table"), "table parameter");

        Table table = db.getTable(tableName);

        List<List<String>> rows = new ArrayList<>();
        for (Row row : table.selectAll()) {
            rows.add(row.getValues());
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("schema", db.getColumns(tableName));
        result.put("types", db.getColumnTypes(tableName));
        result.put("pk", db.getPrimaryKey(tableName));
        result.put("rows", rows);

        Json.write(resp, HttpServletResponse.SC_OK, result);
    }
}
