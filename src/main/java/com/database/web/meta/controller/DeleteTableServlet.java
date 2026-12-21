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
DELETE /metadata/removeTable?table=interns

Removes the table, its data file and its constraints, plus any foreign keys
in other tables that referenced it.
*/
@WebServlet("/metadata/removeTable")
public class DeleteTableServlet extends HttpServlet{

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {

        String tableName = Json.required(req.getParameter("table"), "table parameter");

        db.removeTable(tableName);

        Json.ok(resp, "table removed");
    }
}
