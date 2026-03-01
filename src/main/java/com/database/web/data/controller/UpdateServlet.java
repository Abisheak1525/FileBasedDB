package com.database.web.data.controller;

import java.io.IOException;

import com.database.engine.model.Database;
import com.database.engine.model.Table;
import com.database.web.data.model.UpdateRequest;
import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/update")
public class UpdateServlet extends HttpServlet  {
    private Database db;
    private ObjectMapper mapper;

    @Override
    public void init() throws ServletException {
        try {
            this.db = new Database("/home/abisheak-pt8141/Downloads/DataBase/MyDatabase");
        } catch (IOException e) {}
        this.mapper = new ObjectMapper();
        if (this.db == null) {
            throw new ServletException("Database not initialized");
        }
    }
    
    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        resp.setContentType("application/json");
        
        UpdateRequest ur;
        try {
            ur = mapper.readValue(req.getInputStream(), UpdateRequest.class);
        } catch (IOException e) {
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{ \"error\": \"Invalid JSON request\" }");
            return;
        }

        if(ur.getTable() == null || ur.getTable().isBlank()){
            resp.setStatus(HttpServletResponse.SC_BAD_REQUEST);
            resp.getWriter().write("{ \"error\": \"Table is required1111111\" }");
            return;
        }

        if (ur.getWhere() == null || ur.getWhere().getId() == null) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"WHERE id is required\"}");
            return;
        }

        if (ur.getSet() == null || ur.getSet().isEmpty()) {
            resp.setStatus(400);
            resp.getWriter().write("{\"error\":\"SET values required\"}");
            return;
        }


        Table table  = db.getTable(ur.getTable());
        int id = Integer.parseInt(ur.getWhere().getId());

        for (var entry : ur.getSet().entrySet()) {

            String col = entry.getKey();
            String val = entry.getValue();
            String type = db.getColumnType(table.getTableName(), col);

            if (type.equals("INTEGER")) {
                try {
                    Integer.valueOf(val);
                } catch (NumberFormatException e) {
                    throw new IllegalArgumentException(
                        "Invalid INTEGER value for column: " + col
                    );
                }
            }
        }

        // If all valid → perform update
        for (var entry : ur.getSet().entrySet()) {
            table.updateById(id, entry.getKey(), entry.getValue());
        }

        resp.getWriter().write("{\"status\":\"ok\"}");

    }

}
/*
POST
{
    "table": "employee",
    "where": { "id": "2" },
    "set": {
        "salary": "60000"
    }
}

RESPONSE
{ "status": "ok" }

*/