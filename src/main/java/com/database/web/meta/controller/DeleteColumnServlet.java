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

@WebServlet("/metadata/removeColumn")
public class DeleteColumnServlet extends HttpServlet{

    Database db;
    
    @Override
    public void init() throws ServletException {
        db = DatabaseHolder.getDB();
    }

    @Override
    protected void doDelete(HttpServletRequest req, HttpServletResponse resp)
        throws IOException {

        resp.setContentType("application/json");

        String tableName = req.getParameter("table");
        String column = req.getParameter("column");

        if (tableName == null && column == null) {
            resp.setStatus(404);
            resp.getWriter().write("{\"error\":\"table Name or colum should not be null\"}");
        }

        Table table = db.getTable(tableName);
        if (table == null) {
            resp.setStatus(404);
            resp.getWriter().write("{\"error\":\"table not found\"}");
            return;
        }

        List<String> cols = db.getMetaData().getColumns(tableName);

        if(!cols.contains(column)){
            resp.setStatus(404);
            resp.getWriter().write("{\"error\":\"Column not found\"}");
            return;
        }

        db.removeMetaColumn(tableName, column);

        resp.setStatus(200);
        resp.getWriter().write("{\"Success\":\"Column Removed\"}");

}

}
