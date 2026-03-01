package com.database.web.meta.controller;

import java.io.BufferedReader;
import java.io.IOException;
import java.util.List;
import java.util.Map;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/metadata/update")
public class UpdateMetadataServlet extends HttpServlet {

    private static final ObjectMapper mapper = new ObjectMapper();

    @Override
    @SuppressWarnings("ConvertToStringSwitch")
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        resp.setContentType("application/json");

        // 1️⃣ Read request body
        BufferedReader reader = req.getReader();
        Map<String, String> body = mapper.readValue(reader, Map.class);

        String tableName = body.get("table");
        String column    = body.get("column");
        String field     = body.get("field"); // ref_table | ref_column
        String value     = body.get("value");

        if (tableName == null || column == null || field == null) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid payload");
            return;
        }

        Database db = DatabaseHolder.getDB();
        Table table = db.getTable(tableName);

        if (table == null) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND, "Table not found");
            return;
        }

        // 2️⃣ Load FK list
        List<List<String>> fkMap = db.getForeginKeys(table.getTableName());

        List<String> targetFk = null;

        // 3️⃣ Find FK row for this column
        for (List<String> fk : fkMap) {
            if (fk.get(0).equals(column)) {
                targetFk = fk;
                break;
            }
        }

        // 4️⃣ Create FK entry if not exists
        if (targetFk == null) {
            targetFk = List.of("", "", "");
            fkMap.add(new java.util.ArrayList<>(targetFk));
            targetFk = fkMap.get(fkMap.size() - 1);
            targetFk.set(0, column);
        }

        if ("ref_table".equals(field)) {
            targetFk.set(1, value);
        } else if ("ref_column".equals(field)) {
            targetFk.set(2, value);
        } else {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Unknown field");
            return;
        }

        if (targetFk.get(1).isEmpty() && targetFk.get(2).isEmpty()) {
            fkMap.remove(targetFk);
        }
    

        resp.setStatus(HttpServletResponse.SC_OK);
        resp.getWriter().write("{\"status\":\"ok\"}");
    }
}
