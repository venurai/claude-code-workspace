# JavaDevMate MCP

### Your Personal AI-Powered Java Development Assistant

JavaDevMate MCP is a personal Model Context Protocol (MCP) server built using Java 21 and Spring Boot. It is designed to help developers interact with Java development projects, databases, application logs, and technical information through AI assistants such as Claude Desktop.

The goal is to build a reusable developer assistant that understands natural-language requests and performs useful development tasks through specialized MCP tools.

---

## 1. Project Vision

The primary objective of JavaDevMate MCP is to simplify everyday Java development activities by connecting AI assistants with developer tools and resources.

Instead of manually searching source code, writing repetitive SQL queries, or investigating application logs, developers can ask questions in natural language and let the AI assistant use JavaDevMate MCP to retrieve relevant information.

**Example:**

- Find the Java class containing `EmployeeService`.
- Search for a particular Java method.
- Retrieve employee information from MySQL.
- Generate SQL queries from natural-language questions.
- Analyze application logs.
- Understand Java stack traces.

---

## 2. Technology Stack

| Technology | Purpose |
|---|---|
| Java 21 | Programming language |
| Spring Boot | Application framework |
| Spring AI MCP | MCP server and tool integration |
| Maven | Build and dependency management |
| MySQL | Relational database |
| Spring JDBC | Database connectivity |
| Claude Desktop | MCP client |
| Git & GitHub | Version control and project publishing |

---

## 3. Project Architecture

JavaDevMate MCP follows a layered architecture to separate MCP communication, business logic, and database operations.

```text
                 User
                   |
                   v
             Claude Desktop
                   |
                   v
          JavaDevMate MCP Server
                   |
          +--------+---------+
          |                  |
          v                  v
      MCP Tools          MCP Resources
          |
          v
     Service Layer
          |
     +----+---------+
     |              |
     v              v
  Java Code      Database
   Explorer      Assistant
     |              |
     v              v
 Java Source       MySQL
    Files
```

Additional planned modules include Log Analyzer and Stack Trace Analyzer.

---

## 4. Core Features

### 4.1 Server Information

Provides information about the JavaDevMate MCP server.

Example request:

```text
Get JavaDevMate server information.
```

MCP tool:

```text
get_server_info
```

### 4.2 Java Runtime Information

Retrieves Java runtime and operating system details.

Planned MCP tool:

```text
get_java_runtime_info
```

### 4.3 Database Assistant

Allows developers to retrieve and analyze database information through natural-language requests.

Planned capabilities:

- Discover database schemas.
- Retrieve employee records.
- Search employees by ID.
- Filter records by department.
- Generate SQL from natural-language questions.
- Execute approved read-only SQL queries.
- Return database results to the AI assistant.

Planned MCP tools:

```text
get_database_info
get_database_schema
get_all_employees
get_employee_by_id
execute_readonly_query
```

**Example:**

User:

```text
Show the top 5 highest-paid employees
in the IT department.
```

Claude generates an appropriate SQL query and invokes the JavaDevMate MCP database tool.

JavaDevMate validates and executes the approved query and returns the results.

### 4.4 Java Code Explorer

Helps developers search and explore Java source code.

Planned capabilities:

- Search Java classes.
- Search Java methods.
- Find class references.
- Read Java source files.
- Return matching file paths.
- Display relevant code snippets and line numbers.

Example request:

```text
Find the class that contains EmployeeService.
```

Expected result:

```text
Matching File:

src/main/java/com/example/service/
EmployeeService.java

Class: EmployeeService

Relevant Snippet:
public class EmployeeService {
    ...
}
```

### 4.5 Log Analyzer

Planned capabilities:

- Analyze application log files.
- Identify ERROR and WARN messages.
- Find recurring exceptions.
- Summarize application failures.

### 4.6 Stack Trace Analyzer

Planned capabilities:

- Analyze Java exceptions.
- Identify root causes.
- Highlight problematic classes and methods.
- Suggest possible solutions.

---

## 5. Database Assistant Architecture

The Database Assistant will use the following architecture:

```text
Claude Desktop
      |
      v
JavaDevMate MCP
      |
      v
Database MCP Tools
      |
      v
EmployeeService
      |
      v
JdbcTemplate
      |
      v
MySQL Database
```

The application will use Spring JDBC for database communication.

### Natural Language to SQL

One of the main project objectives is to support dynamic SQL generation.

Instead of creating a separate MCP tool for every possible database query, JavaDevMate will expose a reusable read-only query execution tool.

Example requests:

```text
Show all employees.

Find employee ID 10.

Show employees earning more than 80000.

Count employees in the IT department.

Find the highest-paid employee.

Group employees by department.
```

Claude interprets the requests and generates SQL.

JavaDevMate validates the SQL before execution.

**Security:** Database access will be restricted using a dedicated read-only database account, query validation, execution limits, and schema-level permissions. Destructive SQL operations will not be permitted through the read-only tool.

---

## 6. Project Structure

Proposed project structure:

```text
javadevmate-mcp/
│
├── src/
│   ├── main/
│   │   ├── java/
│   │   │   └── com/
│   │   │       └── javadevmate/
│   │   │           └── mcp/
│   │   │               │
│   │   │               ├── JavaDevMateApplication.java
│   │   │               │
│   │   │               ├── tools/
│   │   │               │   ├── server/
│   │   │               │   ├── database/
│   │   │               │   ├── java/
│   │   │               │   └── logs/
│   │   │               │
│   │   │               ├── service/
│   │   │               │
│   │   │               ├── repository/
│   │   │               │
│   │   │               ├── config/
│   │   │               │
│   │   │               └── model/
│   │   │
│   │   └── resources/
│   │       └── application.properties
│   │
│   └── test/
│
├── pom.xml
│
└── README.md
```

The structure will evolve as additional modules are implemented.

---

## 7. Getting Started

### Prerequisites

Install the following:

- Java 21
- Maven
- MySQL Server
- MySQL Workbench (optional)
- Claude Desktop

### Step 1: Clone the repository

```bash
git clone https://github.com/YOUR_USERNAME/javadevmate-mcp.git
```

### Step 2: Navigate to the project

```bash
cd javadevmate-mcp
```

### Step 3: Build the project

```bash
mvn clean package
```

### Step 4: Run the application

```bash
java -jar target/javadevmate-mcp-0.0.1-SNAPSHOT.jar
```

### Step 5: Configure Claude Desktop

Add the JavaDevMate server to your Claude Desktop MCP configuration.

Example configuration:

```json
{
  "mcpServers": {
    "javadevmate": {
      "command": "java",
      "args": [
        "-jar",
        "C:\\Claude-Workspace\\javadevmate-mcp\\target\\javadevmate-mcp-0.0.1-SNAPSHOT.jar"
      ]
    }
  }
}
```

Replace the JAR path with your actual Windows project location.

Restart Claude Desktop and verify that JavaDevMate MCP is running.

---

## 8. MySQL Configuration

The planned Database Assistant uses MySQL and Spring JDBC.

Create the database:

```sql
CREATE DATABASE javadevmate_db;
```

Configure the database connection in `application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/javadevmate_db
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver
```

Set database credentials using environment variables rather than committing passwords to GitHub.

---

## 9. Development Roadmap

| Phase | Module | Status |
|---|---|---|
| 1 | Project setup and MCP configuration | Completed |
| 2 | Server information tool | Implemented |
| 3 | Java runtime information tool | Planned / implementation |
| 4 | Database connection | Planned / implementation |
| 5 | Database Assistant | Planned |
| 6 | Java Code Explorer | Planned |
| 7 | Log Analyzer | Planned |
| 8 | Stack Trace Analyzer | Planned |
| 9 | Security and testing | Planned |
| 10 | Documentation and GitHub release | Planned |

The roadmap will be updated as implementation progresses.

---

## 10. Future Enhancements

Potential future capabilities include:

- Spring Boot project analysis.
- Java dependency analysis.
- Maven build failure analysis.
- REST API endpoint discovery.
- Database query optimization suggestions.
- Unit test generation assistance.
- Code quality analysis.
- Developer productivity automation.

---

## 11. Project Goals

JavaDevMate MCP aims to:

1. Reduce repetitive Java development activities.
2. Improve developer productivity.
3. Simplify database exploration.
4. Make Java source-code searching easier.
5. Provide intelligent application troubleshooting.
6. Demonstrate practical MCP development using Java and Spring Boot.

---

## 12. Author and Contributions

**Project:** JavaDevMate MCP

**Technology:** Java 21 + Spring Boot + Spring AI MCP

**Repository:** GitHub

This is a personal developer productivity project built to explore MCP server development and AI-powered Java development workflows.

Contributions, suggestions, and feedback are welcome.

---

*JavaDevMate MCP – Bringing AI Assistance into Everyday Java Development.*