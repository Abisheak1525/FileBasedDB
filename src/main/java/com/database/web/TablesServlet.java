package  com.database.web;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

import com.database.engine.model.Database;
import com.database.engine.util.DatabaseHolder;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebServlet("/tables")
public class TablesServlet extends HttpServlet {

    private Database db;

    @Override
    public void init() {
        this.db = DatabaseHolder.getDB();
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws IOException {

        resp.setContentType("application/json");

        List<String> tables = db.getTableNames();

        String json = tables.stream().map(t -> "\"" + t + "\"").collect(Collectors.joining(",", "[", "]"));

        resp.getWriter().write(json);
    }
}

/*
GET /engine-1.0.0/tables
["employee", "department", "company"]
*/ 