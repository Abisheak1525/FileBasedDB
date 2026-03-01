package com.database.web.data.controller;

import java.io.IOException;
import java.util.List;

import com.database.engine.model.Database;
import com.database.engine.model.Row;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/data")
public class DataReadServlet extends HttpServlet {

    private Database db;
    private ObjectMapper mapper;

    @Override
    public void init() {
        this.db = DatabaseHolder.getDB();
        this.mapper = new ObjectMapper();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/json");

        String tableName = req.getParameter("table");

        if (tableName == null || tableName.isBlank()) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"table parameter missing\"}");
            return;
        }

        Table table = db.getTable(tableName);

        List<String> schema = db.getColumns(tableName);

        List<Row> rows = table.selectAll();

        StringBuilder sb = new StringBuilder();
        sb.append("{");

        sb.append("\"schema\":").append(mapper.writeValueAsString(schema)).append(",");
        sb.append("\"rows\":[");

        for (int i = 0; i < rows.size(); i++) {
            sb.append(mapper.writeValueAsString(rows.get(i).getValues()));
            if (i < rows.size() - 1) sb.append(",");
        }

        sb.append("]}");

        resp.getWriter().write(sb.toString());
    }
}
/*

GET /engine-1.0.0/data?table=employee

RESPONSE
{
    "schema": ["id", "name", "salary", "dept_id"],
    "rows": [
        ["1", "Abi", "45000", "1"],
        ["2", "John", "52000", "2"]
    ]
}

*/