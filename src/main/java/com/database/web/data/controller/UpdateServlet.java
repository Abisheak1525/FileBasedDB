package com.database.web.data.controller;

import java.io.IOException;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.database.web.Json;
import com.database.web.data.model.UpdateRequest;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
POST /update
{
    "table": "employee",
    "where": { "id": "2" },
    "set": { "salary": "60000" }
}

200 { "status": "ok" }
404 { "error": "Row not found" }
400 { "error": "..." }   unknown column, invalid value, duplicate id
*/
@WebServlet("/update")
public class UpdateServlet extends HttpServlet  {
    private Database db;

    @Override
    public void init() throws ServletException {
        this.db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        UpdateRequest ur = Json.MAPPER.readValue(req.getInputStream(), UpdateRequest.class);
        if (ur == null) {
            throw new IllegalArgumentException("Request body is required");
        }

        String tableName = Json.required(ur.getTable(), "Table");

        if (ur.getWhere() == null) {
            throw new IllegalArgumentException("WHERE id is required");
        }
        String id = Json.required(ur.getWhere().getId(), "WHERE id");

        if (ur.getSet() == null || ur.getSet().isEmpty()) {
            throw new IllegalArgumentException("SET values required");
        }

        Table table = db.getTable(tableName);

        if (!table.updateById(id, ur.getSet())) {
            Json.error(resp, HttpServletResponse.SC_NOT_FOUND, "Row not found: " + id);
            return;
        }

        Json.ok(resp, "ok");
    }
}
