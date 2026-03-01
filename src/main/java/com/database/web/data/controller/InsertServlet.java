package com.database.web.data.controller;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.database.engine.model.Database;
import com.database.engine.model.Row;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.database.web.data.model.InsertRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/insert")
public class InsertServlet extends HttpServlet {

    private Database db;
    private ObjectMapper mapper;

    @Override
    public void init() throws ServletException {
        this.db = DatabaseHolder.getDB();
        this.mapper = new ObjectMapper();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/json");

        InsertRequest ir;
        try {
            ir = mapper.readValue(req.getInputStream(), InsertRequest.class);
        } catch (IOException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Invalid JSON\"}");
            return;
        }

        if (ir.getTable() == null || ir.getTable().isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Table is required\"}");
            return;
        }

        if (ir.getValues() == null || ir.getValues().isEmpty()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Values required\"}");
            return;
        }

        Table table = db.getTable(ir.getTable());
        if (table == null) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"Table not found\"}");
            return;
        }

        List<String> columnTypes = db.getColumnTypes(table.getTableName());
        List<String> schema = db.getColumns(ir.getTable());
        Map<String, String> values = ir.getValues();

        List<String> row = new ArrayList<>();
        for(String cc : columnTypes){
            System.err.print(cc+ " ");
        }

        for (int i = 0; i < schema.size(); i++) {

            String col = schema.get(i);
            String type = columnTypes.get(i);
            String v = values.get(col);

            if (v == null) {
                row.add("");
                continue;
            }

            if (type.equals("int")) {
                try {
                    Integer.valueOf(v);
                } catch (NumberFormatException e) {
                    resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
                    resp.getWriter().write(
                        "{\"error\":\"Invalid value for column '" + col + "'. Expected integer but got: " + v + "\"}"
                    );
                    return;
                }
            }

            row.add(v);
        }
        try {
            table.insert(new Row(row).toLine());
        } catch (IOException e) {}

        resp.getWriter().write("{\"status\":\"ok\"}");
    }
}


/*
{
    "table": "employee",
    "values": {
        "id": 6,
        "name": "NewUser",
        "salary": 70000,
        "dept_id": 2
    }
}

{ "status": "inserted" }

*/