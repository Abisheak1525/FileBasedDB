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

@WebServlet("/metadata/newtable")
public class CreateTableServlet extends HttpServlet {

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

        String tableName  = body.get("table");
        String primaryKey = body.get("primaryKey");
        String dataType = body.get("dataType");

        /* ---------- BASIC VALIDATION ---------- */
        if (isBlank(tableName) || isBlank(primaryKey)) {
            resp.setStatus(400);
            resp.getWriter().write(
                "{\"error\":\"table and primaryKey are required\"}"
            );
            return;
        }

        /* ---------- NAME SAFETY ---------- */
        if (!isValidIdentifier(tableName) || !isValidIdentifier(primaryKey) || !isValidIdentifier(dataType)) {
            resp.setStatus(400);
            resp.getWriter().write(
                "{\"error\":\"invalid table or primary key or datatype name\"}"
            );
            return;
        }

        /* ---------- TABLE EXISTS ---------- */
        // if (db.getTable(tableName) != null) {
        //     resp.setStatus(409);
        //     resp.getWriter().write(
        //         "{\"error\":\"table already exists\"}"
        //     );
        //     return;
        // }

        try {
            db.createTable(tableName, primaryKey+":"+dataType);

            resp.setStatus(201);
            resp.getWriter().write(
                "{\"status\":\"table created\"}"
            );

        } catch (IOException e) {
            resp.setStatus(500);
            resp.getWriter().write(
                "{\"error\":\"failed to create table\"}"
            );
        }
    }

    /* ---------- HELPERS ---------- */

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private boolean isValidIdentifier(String s) {
        return s.matches("[a-zA-Z_][a-zA-Z0-9_]*");
    }
}
