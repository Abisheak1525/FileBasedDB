package com.database.web;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import com.database.engine.meta.MetaDataManager;
import com.database.engine.model.Database;
import com.database.engine.util.DatabaseHolder;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/schema")
public class SchemaServlet extends HttpServlet {

    private Database db;
    private MetaDataManager metadata;
    private ObjectMapper mapper;

    @Override
    public void init() throws ServletException {
        this.db = DatabaseHolder.getDB();
        this.metadata = db.getMetaData();
        this.mapper = new ObjectMapper();

        if (this.db == null) {
            throw new ServletException("Database not initialized");
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/json");

        String table = req.getParameter("table");

        if (table == null || table.isBlank()) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{\"error\":\"table parameter missing\"}");
            return;
        }

        List<String> columns = db.getColumns(table);

        List<ColumnSchema> schema = new ArrayList<>();

        for (String col : columns) {
            String type = "STRING";
            try {
                type = metadata.getColumnType(table, col);
            } catch (IOException e) {}
            schema.add(new ColumnSchema(col, type));
        }

        mapper.writeValue(resp.getWriter(), schema);
    }

    static class ColumnSchema {
        public String name;
        public String type;

        public ColumnSchema(String name, String type) {
            this.name = name;
            this.type = type;
        }
    }
}

/*

GET /engine-1.0.0/schema?table=employee

[
    { "name": "id", "type": "INT" },
    { "name": "name", "type": "STRING" },
    { "name": "salary", "type": "INT" },
    { "name": "dept_id", "type": "INT" }
]

*/