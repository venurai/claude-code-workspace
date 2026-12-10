# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project

The Employee Management System is an organization's core HR records. It stores employees' personal and contact details, their residential addresses, the professional certificates they hold, and extra details for employees who hold a manager position.

Employees are identified by a CPR (national ID) number, and addresses are recorded as Building / Road / Block / City.

Full feature list and legacy details: see `docs/EmployeeManagementSystem.md`.


## Commands

Run from this directory (`struts2-app/`, where `pom.xml` lives):

- Build WAR: `mvn clean package` → `target/struts2-sample.war`
- Deploy: no Maven deploy plugin is configured. Copy the WAR into a TomEE `webapps/` directory (or deploy via the TomEE console). `tomee.xml` here is not packaged in the WAR; its `jdbc/mysql` `<Resource>` must be present in the TomEE server's `conf/tomee.xml`.
- Database: `sample.sql` must be run against MySQL to create tables and seed data (database `employee_management`, `root`/`root` per `tomee.xml`).

## Architecture

Request flow, which spans several files:

1. **Struts 2 entry**: `StrutsPrepareAndExecuteFilter` (`WEB-INF/web.xml`) on `/*`. Actions are discovered by the **Convention plugin** from `@Action`/`@Results` annotations on classes in `employee.action` — there is no action mapping in `struts.xml`. `struts.xml` only defines the `default` package (namespace `/`), its interceptors, and the global `layout` result.
2. **Interceptor stack** (`employeeStack`, the package default) runs `EJBInterceptor` → `ExceptionInterceptor` → `defaultStack`:
   - `EJBInterceptor` reflectively injects every `@EJB` field of the action by looking up `java:global/struts2-sample/<SimpleClassName>`. This is how actions get `ManagerBean`; don't add `@EJB` fields expecting them to be injected outside this stack.
   - `ExceptionInterceptor` turns any exception from the action into a session-page re-render with an action error (`BusinessException` message, or the generic "Some error occur while processing").
3. **Page rendering**: actions return `"layout"` (global result, `type="tiles"`). `CommonAction.toPage(jsp)` stores the JSP path in the session under `page`; `layout.jsp` is a Tiles template that inserts `header.jsp`, `footer.jsp`, and the `S2:page` attribute. `toSessionPage()` re-renders the last page after an error. JSPs are in `src/main/webapp/`, with the page list in `managers-list.jsp` and form in `save-manager.jsp`.
4. **Business layer**: `ManagerBean` (`@Stateless @LocalBean`, `bean/`) gets its `EntityManager` via `@PersistenceContext` and delegates to `ManagerDao` (`dao/`), which holds all the JPA logic (Criteria API search/count, persist/merge, bulk update). `ManagerDao` is not a bean; it is constructed inside the bean's setter.
5. **Persistence**: one persistence unit `MY_PERSISTENCE_UNIT` (`META-INF/persistence.xml`, JTA, `jdbc/mysql`, `MySQL8Dialect`, SQL logging on).
   - Entity hierarchy: `Employee` (table `employee`) is the JOINED-inheritance root; `Manager` extends it (table `manager`, PK `mngr_id`). `Address` and `Certificate` are separate entities; `Employee` cascades to `Address` (ManyToOne) and `Certificate` (OneToMany, eager).
   - Column names are prefixed per table (`emp_`, `mngr_`, `addr_`, `cert_`). Each table has audit columns (`*_creation_date/user`, `*_update_date/user`) and `*_active`; the DAO sets them manually with the hard-coded user `"Test"`.
   - Criteria-API metamodel classes (`Manager_`, `Employee_`, `Address_`, `Certificate_`) are **hand-written** `@StaticMetamodel` files, not generated. When you add or rename an entity field used in criteria queries, update the matching `_` class too.
6. **Exceptions**: `BusinessException` (checked) is the intended user-facing error type. `ExceptionInterceptor` shows its message to the user; any other exception is swallowed (not logged by the interceptor) and replaced with the generic message.

## Things to know before changing code

- `ManagerAction.saveManager()` contains a debug line `System.out.println(5/0);` that always throws `ArithmeticException`, so saving a manager currently always fails with "Some error occur while processing". Remove it when fixing save behavior; don't mistake it for a real bug in the DAO.
- `ManagerAction.prepare()` prints the injected bean to stdout; the `validate()` method also reads raw request parameters via `ActionContext`.
- Build config conflicts: `pom.xml` sets `maven.compiler.source/target` to 21 in properties but the `maven-compiler-plugin` configuration overrides them to 11. The plugin config wins.
- `sample.sql` uses PostgreSQL syntax (`serial`, `drop schema public cascade`, `create schema public`) while the runtime is MySQL (`tomee.xml` JDBC URL, `MySQL8Dialect`, `mysql-connector-j`). The script will not run unchanged on MySQL.
- `struts.xml` sets `struts.devMode=true`; `log4j2.xml` turns off `com.opensymphony.xwork2` and `org.apache.struts2` logging.
- `javaee-api` 8.0 is `provided` and `javax.ejb-api` is compile scope; the app uses the `javax.*` namespace (not `jakarta.*`), so keep it on TomEE 8/javax-based runtimes.
- The git repository root is the parent `workspace-v1/` folder, not `struts2-app/`.
