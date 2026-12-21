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
PUT /metadata/renameTable
{ "oldTable": "interns", "newTable": "trainees" }
*/
@WebServlet("/metadata/renameTable")
public class RenameTableServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPut(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        Map<String, String> body = Json.readObject(req);

        String oldTable = Json.required(body.get("oldTable"), "oldTable");
        String newTable = Json.required(body.get("newTable"), "newTable");

        db.renameTable(oldTable, newTable);

        Json.ok(resp, "table renamed");
    }
}
