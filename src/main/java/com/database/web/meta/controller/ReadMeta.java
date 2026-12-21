package com.database.web.meta.controller;

import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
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
GET /metadata?table=employee
{
  "columns": [ { "name": "id", "type": "int" }, ... ],
  "pk": "id",                                   (null when none is defined)
  "fk": { "dept_id": { "table": "department", "column": "id" } }
}
*/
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

        String tableName = Json.required(req.getParameter("table"), "table parameter");

        db.getTable(tableName);

        List<String> columns     = db.getColumns(tableName);
        List<String> columnTypes = db.getColumnTypes(tableName);

        List<Map<String, String>> columnList = new ArrayList<>();
        for (int i = 0; i < columns.size(); i++) {
            Map<String, String> c = new LinkedHashMap<>();
            c.put("name", columns.get(i));
            c.put("type", columnTypes.get(i));
            columnList.add(c);
        }

        Map<String, Map<String, String>> fkMap = new LinkedHashMap<>();
        for (List<String> fk : db.getForeginKeys(tableName)) {
            // fk = [column, refTable, refColumn]
            fkMap.put(fk.get(0), Map.of("table", fk.get(1), "column", fk.get(2)));
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("columns", columnList);
        result.put("pk", db.getPrimaryKey(tableName));
        result.put("fk", fkMap);

        Json.write(resp, HttpServletResponse.SC_OK, result);
    }
}
