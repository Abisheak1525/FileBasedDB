package com.database.web.meta.controller;

import java.io.IOException;

import com.database.engine.model.Database;
import com.database.engine.util.DatabaseHolder;
import com.database.web.Json;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
DELETE /metadata/removeColumn?table=employee&column=bonus

Removes the column from the schema, its constraints, and every data row.
The primary key cannot be removed.
*/
@WebServlet("/metadata/removeColumn")
public class DeleteColumnServlet extends HttpServlet{

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
        throws IOException {

        String tableName = Json.required(req.getParameter("table"), "table parameter");
        String column = Json.required(req.getParameter("column"), "column parameter");

        db.removeMetaColumn(tableName, column);

        Json.ok(resp, "column removed");
    }
}
