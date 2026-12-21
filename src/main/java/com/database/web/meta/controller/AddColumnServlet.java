package com.database.web.meta.controller;

import java.io.IOException;
import java.util.Map;

import com.database.engine.model.Database;
import com.database.engine.util.DatabaseHolder;
import com.database.web.Json;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
POST /metadata/column
{ "table": "employee", "column": "bonus", "type": "int",
  "refTable": "", "refColumn": "" }      reference fields optional (both or neither)

201 { "status": "column added" }
400 { "error": "..." }
*/
@WebServlet("/metadata/column")
public class AddColumnServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Map<String, String> body = Json.readObject(req);

        String table     = Json.required(body.get("table"), "Table");
        String column    = Json.required(body.get("column"), "Column name");
        String type      = Json.required(body.get("type"), "Type");
        String refTable  = body.get("refTable");
        String refColumn = body.get("refColumn");

        boolean hasRefTable = !Json.isBlank(refTable);
        boolean hasRefColumn = !Json.isBlank(refColumn);
        if (hasRefTable != hasRefColumn) {
            throw new IllegalArgumentException(
                "Give both a reference table and a reference column, or neither");
        }
        boolean hasFK = hasRefTable;

        db.getTable(table);
        String normalizedType = Database.normalizeType(type);

        /* ---------- FOREIGN KEY VALIDATION (before changing anything) ---------- */
        String storedRefColumn = null;
        if (hasFK) {
            refTable = refTable.trim();
            if (!db.tableExists(refTable)) {
                throw new IllegalArgumentException("Referenced table not found: " + refTable);
            }
            for (String c : db.getColumns(refTable)) {
                if (c.equalsIgnoreCase(refColumn.trim())) {
                    storedRefColumn = c;
                }
            }
            if (storedRefColumn == null) {
                throw new IllegalArgumentException(
                    "Referenced column not found: " + refTable + "." + refColumn.trim());
            }
            String refType = db.getColumnType(refTable, storedRefColumn);
            String newType = normalizedType.equals("int") ? "INTEGER" : "STRING";
            if (!refType.equals(newType)) {
                throw new IllegalArgumentException("Type mismatch: " + refTable + "." + storedRefColumn
                    + " is " + refType.toLowerCase() + " but the new column is " + normalizedType);
            }
        }

        /* ---------- APPLY CHANGES ---------- */
        db.addColumn(table, column, normalizedType);

        if (hasFK) {
            db.addForeignKey(table, column, refTable, storedRefColumn);
        }

        Json.write(resp, HttpServletResponse.SC_CREATED, Map.of("status", "column added"));
    }
}
