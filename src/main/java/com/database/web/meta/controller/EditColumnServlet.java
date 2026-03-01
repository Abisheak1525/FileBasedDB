package com.database.web.meta.controller;

import java.io.IOException;
import java.util.List;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;


@WebServlet("/metadata/renameColumn")
public class EditColumnServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/json");

        // Read JSON body
        StringBuilder sb = new StringBuilder();
        String line;

        try (var reader = req.getReader()) {
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
        }

        String body = sb.toString();

        if (body.isEmpty()) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"Empty body\"}");
            return;
        }

        String tableName = body.split("\"table\"\\s*:\\s*\"")[1].split("\"")[0];
        String oldCol    = body.split("\"oldColumn\"\\s*:\\s*\"")[1].split("\"")[0];
        String newCol    = body.split("\"newColumn\"\\s*:\\s*\"")[1].split("\"")[0];

        if (tableName == null || oldCol == null || newCol == null) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"Missing required fields\"}");
            return;
        }

        Table table = db.getTable(tableName);
        if (table == null) {
            resp.setStatus(404);
            resp.getWriter().write("{\"error\":\"Table not found\"}");
            return;
        }

        List<String> cols = db.getMetaData().getColumns(tableName);

        if (!cols.contains(oldCol)) {
            resp.setStatus(404);
            resp.getWriter().write("{\"error\":\"Column not found\"}");
            return;
        }

        db.renameColumn(tableName, oldCol, newCol);

        resp.setStatus(200);
        resp.getWriter().write("{\"success\":\"Column renamed\"}");
    }
}
