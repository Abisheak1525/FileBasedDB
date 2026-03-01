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

@WebServlet("/metadata")
public class ReadMeta extends HttpServlet {

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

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

        List<String> columns     = db.getColumns(tableName);
        List<String> columnTypes = db.getColumnTypes(tableName);

        if (columns.size() != columnTypes.size()) {
            resp.setStatus(500);
            resp.getWriter().write("{\"error\":\"schema corrupted\"}");
            return;
        }

        String primaryKey = db.getPrimaryKey(tableName);
        if (primaryKey == null) {
            resp.setStatus(500);
            resp.getWriter().write("{\"error\":\"primary key not defined\"}");
            return;
        }

        List<List<String>> foreignKeys = db.getForeginKeys(tableName);

        /* ---------- BUILD JSON ---------- */
        StringBuilder sb = new StringBuilder();
        sb.append("{");

        /* columns */
        sb.append("\"columns\":[");
        for (int i = 0; i < columns.size(); i++) {
            sb.append("{")
              .append("\"name\":\"").append(columns.get(i)).append("\",")
              .append("\"type\":\"").append(columnTypes.get(i)).append("\"")
              .append("}");
            if (i < columns.size() - 1) sb.append(",");
        }
        sb.append("],");

        /* primary key */
        sb.append("\"pk\":\"").append(primaryKey).append("\",");

        /* foreign keys */
        sb.append("\"fk\":{");
        for (int i = 0; i < foreignKeys.size(); i++) {
            List<String> fk = foreignKeys.get(i);
            // fk = [column, refTable, refColumn]

            sb.append("\"").append(fk.get(0)).append("\":{")
              .append("\"table\":\"").append(fk.get(1)).append("\",")
              .append("\"column\":\"").append(fk.get(2)).append("\"")
              .append("}");

            if (i < foreignKeys.size() - 1) sb.append(",");
        }
        sb.append("}");

        sb.append("}");

        resp.getWriter().write(sb.toString());
    }
}
