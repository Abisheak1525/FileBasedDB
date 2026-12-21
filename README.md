# FileBasedDB

A simple file-based relational database engine built in Java, supporting table creation, constraints, and complex queries with joins and aggregations. Includes both a console interface and a web API for easy interaction.

## Features

- **Table Management**: Create tables with custom schemas, primary keys, and foreign key constraints.
- **Query Execution**: Support for SELECT queries with WHERE, JOIN, GROUP BY, HAVING, ORDER BY, and aggregations (SUM, AVG, COUNT, etc.).
- **Analytics Queries**: Pre-built reports for common analytics, such as salary summaries by company or department.
- **Web API**: RESTful endpoints returning JSON responses for schema, data, and query execution.
- **Web UI**: Simple HTML interface for viewing reports, browsing data, and managing metadata.
- **File-Based Storage**: Data stored in text files for simplicity and portability.

## Prerequisites

- Java 21 or higher
- Maven 3.6 or higher
- Apache Tomcat 10+ (for web deployment)

## Installation

1. Clone or download the project.
2. Navigate to the project root directory.
3. Build the project:
   ```bash
   mvn clean compile
   ```

## Usage

### Console Application

Run the interactive console for manual table creation and querying:

```bash
mvn exec:java
```

The console provides two main options:
1. **Analytics Queries**: Choose from pre-built reports (e.g., total salary by company, average salary per company).
2. **Manual Queries**: Create new tables or query existing ones interactively.

### Web Application

1. Install Apache Tomcat 10+ (download from https://tomcat.apache.org/ and extract to a folder, e.g., `c:\Users\abish\OneDrive\Desktop\DB\apache-tomcat-10.1.54`).
2. Package the application as a WAR file:
   ```bash
   cd "c:\Users\abish\OneDrive\Desktop\DB\FileBasedDB"
   mvn clean package
   ```
3. Deploy to Tomcat:
   ```bash
   # Copy the WAR to Tomcat webapps
   Copy-Item "c:\Users\abish\OneDrive\Desktop\DB\FileBasedDB\target\engine-1.0.0.war" "c:\Users\abish\OneDrive\Desktop\DB\apache-tomcat-10.1.54\webapps\"
   
   # Start Tomcat
   cd "c:\Users\abish\OneDrive\Desktop\DB\apache-tomcat-10.1.54\bin"
   .\startup.bat
   ```
4. Access the web interface at `http://localhost:8080/engine-1.0.0/`.

To stop Tomcat:
```bash
cd "c:\Users\abish\OneDrive\Desktop\DB\apache-tomcat-10.1.54\bin"
.\shutdown.bat
```

The web UI includes tabs for Reports, Data, and Meta, allowing you to build queries visually and view results.

### API Endpoints

The web API provides the following endpoints:

- **GET /schema?table=<table_name>**: Retrieve the schema (columns) for a specific table.
- **POST /query**: Execute a custom query. Send a JSON payload with query details.

#### Query API Example

Use tools like `curl` or Postman to send a POST request to `/query`:

```bash
curl -X POST http://localhost:8080/engine-1.0.0/query \
  -H "Content-Type: application/json" \
  -d '{
    "baseTable": "employee",
    "tables": ["employee", "department", "company"],
    "measures": [
      {"type": "SUM", "column": "employee.salary", "alias": "total_salary"}
    ],
    "dimensions": [
      {"column": "company.name"},
      {"column": "department.name"},
      {"column": "employee.name"}
    ],
    "filters": [
      {"column": "company.name", "operator": "EQ", "value": "Infosys", "scope": "WHERE"},
      {"column": "department.name", "operator": "EQ", "value": "HR", "scope": "WHERE"}
    ]
  }'
```

Response: JSON array of query results.

## Database Location

The console app and the web app read the same database directory, resolved in this order:

1. JVM system property `-Dfiledb.dir=<path>`
2. Environment variable `FILEDB_DIR`
3. Default: `<user home>/Downloads/DataBase/DataBase/MyDatabase`

For Tomcat, set it in `bin/setenv.bat` (Windows) or `bin/setenv.sh`, for example:

```bat
set "CATALINA_OPTS=%CATALINA_OPTS% -Dfiledb.dir=C:\path\to\MyDatabase"
```

For the console app: `mvn exec:java -Dfiledb.dir=MyDatabase` uses the sample data in this repository.

## Tests

```bash
mvn test
```

## Deployment

To deploy on Tomcat:

1. Build the WAR:
   ```bash
   cd /path/to/project
   mvn clean package
   ```
2. Navigate to Tomcat webapps:
   ```bash
   cd /path/to/tomcat/webapps
   ```
3. Remove old deployment (if exists):
   ```bash
   rm -rf engine-1.0.0 engine-1.0.0.war
   ```
4. Copy the new WAR:
   ```bash
   cp /path/to/project/target/engine-1.0.0.war .
   ```
5. Restart Tomcat:
   ```bash
   cd ../bin
   ./shutdown.sh
   ./startup.sh
   ```

For Windows, use PowerShell equivalents (e.g., `Remove-Item`, `Copy-Item`).

## Project Structure

- `src/main/java/`: Java source code
  - `com.database.engine/`: Core engine (Main, model, plans, etc.)
  - `com.database.web/`: Servlets for web API
- `src/main/webapp/`: Web resources (HTML, JS, CSS)
- `MyDatabase/`: Sample database directory (created at runtime)
  - `metadata/`: Table schemas and constraints
  - `tables/`: Data files

## Contributing

Feel free to submit issues or pull requests for improvements.

## License

This project is for educational purposes.