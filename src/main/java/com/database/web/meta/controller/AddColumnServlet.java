package com.database.web.meta.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.Map;

import com.database.engine.model.Database;
import com.database.engine.util.DatabaseHolder;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/metadata/column")
public class AddColumnServlet extends HttpServlet {

    private Database db;
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");

        BufferedReader reader = req.getReader();
        @SuppressWarnings("unchecked")
        Map<String, String> body = mapper.readValue(reader, Map.class);

        String table     = body.get("table");
        String column    = body.get("column");
        String type      = body.get("type");
        String refTable  = body.get("refTable");
        String refColumn = body.get("refColumn");

        /* ---------- BASIC VALIDATION ---------- */
        if (isBlank(table) || isBlank(column) || isBlank(type)) {
            resp.setStatus(400);
            resp.getWriter().write(
                "{\"error\":\"table, column and type are required\"}"
            );
            return;
        }

        if (db.getTable(table) == null) {
            resp.setStatus(404);
            resp.getWriter().write(
                "{\"error\":\"table not found\"}"
            );
            return;
        }

        /* ---------- COLUMN EXISTS CHECK ---------- */
        if (db.getColumns(table).contains(column)) {
            resp.setStatus(409);
            resp.getWriter().write(
                "{\"error\":\"column already exists\"}"
            );
            return;
        }

        /* ---------- FOREIGN KEY VALIDATION ---------- */
        boolean hasFK = !isBlank(refTable) && !isBlank(refColumn);
        if (hasFK) {

            // referenced table exists
            if (db.getTable(refTable) == null) {
                resp.setStatus(400);
                resp.getWriter().write(
                    "{\"error\":\"referenced table not found\"}"
                );
                return;
            }

            // referenced column exists
            if (!db.getColumns(refTable).contains(refColumn)) {
                resp.setStatus(400);
                resp.getWriter().write(
                    "{\"error\":\"referenced column not found\"}"
                );
                return;
            }

            // prevent PK being FK
            String pk = db.getPrimaryKey(table);
            if (column.equals(pk)) {
                resp.setStatus(400);
                resp.getWriter().write(
                    "{\"error\":\"primary key cannot be a foreign key\"}"
                );
                return;
            }
        }

        /* ---------- APPLY CHANGES ---------- */
        try {
            // 1️⃣ Add column to schema
            db.addColumn(table, column, type);

            if (hasFK) {
                resp.getWriter().write("found" + refColumn  + " " + refTable);
                db.addForeignKey(table, column, refTable, refColumn);
            }

            resp.setStatus(201);
            resp.getWriter().write(
                "{\"status\":\"column added\"}"
            );

        } catch (IOException e) {
            resp.setStatus(500);
            resp.getWriter().write(
                "{\"error\":\"failed to add column\"}"
            );
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }
}
