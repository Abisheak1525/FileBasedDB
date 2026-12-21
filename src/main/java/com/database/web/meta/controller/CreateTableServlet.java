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
POST /metadata/newtable
{ "table": "interns", "primaryKey": "intern_id", "dataType": "int" }

201 { "status": "table created" }
400 { "error": "..." }   invalid name/type, or the table already exists
*/
@WebServlet("/metadata/newtable")
public class CreateTableServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {

        Map<String, String> body = Json.readObject(req);

        String tableName  = Json.required(body.get("table"), "Table name");
        String primaryKey = Json.required(body.get("primaryKey"), "Primary key");
        String dataType   = Json.required(body.get("dataType"), "Primary key type");

        db.createTable(tableName, primaryKey, dataType);

        Json.write(resp, HttpServletResponse.SC_CREATED, Map.of("status", "table created"));
    }
}
