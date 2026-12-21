package com.database.web.data.controller;

import java.io.IOException;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.database.web.Json;
import com.database.web.data.model.DeleteRequest;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
POST /delete
{ "table": "employee", "id": "3" }

200 { "status": "deleted" }
404 { "error": "Row not found" }
*/
@WebServlet("/delete")
public class DeleteServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() {
        this.db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        DeleteRequest dr = Json.MAPPER.readValue(req.getInputStream(), DeleteRequest.class);
        if (dr == null) {
            throw new IllegalArgumentException("Request body is required");
        }

        String tableName = Json.required(dr.getTable(), "Table");
        String id = Json.required(dr.getId(), "id");

        Table table = db.getTable(tableName);

        if (!table.deleteById(id)) {
            Json.error(resp, HttpServletResponse.SC_NOT_FOUND, "Row not found: " + id);
            return;
        }

        Json.ok(resp, "deleted");
    }
}
