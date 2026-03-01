package com.database.web.meta.controller;

import java.io.IOException;
import java.util.Map;

import com.database.engine.model.Database;
import com.database.engine.util.DatabaseHolder;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;

@WebServlet("/metadata/renameTable")
public class RenameTableServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/json");

        ObjectMapper mapper = new ObjectMapper();
        Map<String, String> body =
                mapper.readValue(req.getReader(), Map.class);

        String oldTable = body.get("oldTable");
        String newTable = body.get("newTable");

        if (oldTable == null || newTable == null) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"Missing fields\"}");
            return;
        }

        if (db.getTable(oldTable) == null) {
            resp.setStatus(404);
            resp.getWriter().write("{\"error\":\"Table not found\"}");
            return;
        }

        db.renameTable(oldTable, newTable);

        resp.setStatus(200);
        resp.getWriter().write("{\"success\":\"Table renamed\"}");
    }
}
