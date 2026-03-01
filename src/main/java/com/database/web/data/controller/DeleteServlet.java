package com.database.web.data.controller;

import java.io.IOException;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.engine.util.DatabaseHolder;
import com.database.web.data.model.DeleteRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/delete")
public class DeleteServlet extends HttpServlet {

    private Database db;
    private ObjectMapper mapper;

    @Override
    public void init() {
        this.db = DatabaseHolder.getDB();
        this.mapper = new ObjectMapper();
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/json");

        DeleteRequest dr;
        try {
            dr = mapper.readValue(req.getInputStream(), DeleteRequest.class);
        } catch (IOException e) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"Invalid JSON\"}");
            return;
        }

        if (dr.getTable() == null || dr.getId() == null) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"Table and id required\"}");
            return;
        }

        Table table = db.getTable(dr.getTable());

        table.deleteById(Integer.parseInt(dr.getId()));

        resp.getWriter().write("{\"status\":\"ok\"}");
    }
}

/*
POST
{
    "table": "employee",
    "id": "3"
}

RESPONSE
{ "status": "deleted" }

*/