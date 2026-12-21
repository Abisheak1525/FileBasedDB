package  com.database.web;
import java.io.IOException;

import com.database.engine.model.Database;
import com.database.engine.util.DatabaseHolder;

import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/*
GET /tables
["employee", "department", "company"]
*/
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

        Json.write(resp, HttpServletResponse.SC_OK, db.getTableNames());
    }
}
