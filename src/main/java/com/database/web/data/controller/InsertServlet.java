package com.database.web.data.controller;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.database.web.Json;
import com.database.web.data.model.InsertRequest;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
POST /insert
{
    "table": "employee",
    "values": { "id": 6, "name": "NewUser", "salary": 70000, "dept_id": 2 }
}

201 { "status": "inserted" }
400 { "error": "..." }   invalid value, missing primary key, or the id already exists

Columns missing from "values" are stored empty (except the primary key).
*/
@WebServlet("/insert")
public class InsertServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() throws ServletException {
        this.db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        InsertRequest ir = Json.MAPPER.readValue(req.getInputStream(), InsertRequest.class);
        if (ir == null) {
            throw new IllegalArgumentException("Request body is required");
        }

        String tableName = Json.required(ir.getTable(), "Table");

        if (ir.getValues() == null || ir.getValues().isEmpty()) {
            throw new IllegalArgumentException("Values required");
        }

        Table table = db.getTable(tableName);
        Map<String, String> values = ir.getValues();

        List<String> row = new ArrayList<>();
        for (String col : db.getColumns(tableName)) {
            String v = values.get(col);
            row.add(v == null ? "" : v);
        }

        table.insertRow(row);

        Json.write(resp, HttpServletResponse.SC_CREATED, Map.of("status", "inserted"));
    }
}
