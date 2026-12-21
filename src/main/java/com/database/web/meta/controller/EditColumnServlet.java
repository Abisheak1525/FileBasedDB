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
PUT /metadata/renameColumn
{ "table": "employee", "oldColumn": "salary", "newColumn": "pay" }
*/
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

        Map<String, String> body = Json.readObject(req);

        String tableName = Json.required(body.get("table"), "table");
        String oldCol    = Json.required(body.get("oldColumn"), "oldColumn");
        String newCol    = Json.required(body.get("newColumn"), "newColumn");

        db.renameColumn(tableName, oldCol, newCol);

        Json.ok(resp, "column renamed");
    }
}
