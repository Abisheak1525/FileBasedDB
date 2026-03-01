package com.database.web.meta.controller;

import java.io.IOException;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/metadata/removeTable")
public class DeleteTableServlet extends HttpServlet{
    Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {

        resp.setContentType("application/json");

        String tableName = req.getParameter("table");

        if (tableName == null || tableName.isBlank()) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"table parameter required\"}");
            return;
        }

        /* ---------- TABLE EXISTS ---------- */
        Table table = db.getTable(tableName);
        if (table == null) {
            resp.setStatus(404);
            resp.getWriter().write("{\"error\":\"table not found\"}");
            return;
        }

        db.removeTable(tableName);
        resp.setStatus(200);
        resp.getWriter().write("{\"Success\":\"Table Removed\"}");
    }

}
