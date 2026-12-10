# Employee Management System – Struts 2 → Spring Boot API + React Migration

## 1. What the application does (business context)
An internal HR application used by HR staff to maintain employee records: personal and
contact details, home addresses, professional certificates, and manager details
(degree and allowance). <~N users, internal network only.>

Main business areas:
- Employee management – create, view, search, edit, deactivate employees
- Address management – create/edit addresses (Building / Road / Block / City) and link them to employees
- Certificate management – add, edit, deactivate an employee's certificates (title + year)
- Manager management – promote an employee to manager, set degree and allowance, demote
- Reports – headcount, payroll (salary + allowance), certificate and manager statistics

Key terms:
- **CPR** = the employee's national ID number (`emp_cpr`)
- **Manager** = an employee with an extra row in `manager`; `mngr_id` IS the `emp_id` (1-to-1, shared primary key)
- **Degree** = manager grade/level (`mngr_degree`); drives the allowance
- **Allowance** = extra pay for managers (`mngr_allowance`); total pay = salary + allowance
- **Active flag** = soft delete (`*_active`: 1 = active, 0 = deactivated); records are not physically deleted
- **Audit columns** = `*_creation_date`, `*_creation_user`, `*_update_date`, `*_update_user` on every table

Full feature list, business rules and legacy details: see `docs/Employee_Management_Project_Overview.md`

## 2. Migration goal
- Convert the legacy Struts 2 app into two modules:
  - `spring-boot-api/` – Spring Boot REST API (Java 21)
  - `ui-app/` – React + TypeScript (Vite)
- **Same functionality, same business rules, same validations.** This is a migration, not a redesign.
- The database already exists and is in use. **Do not change the schema.** Entities must map to existing tables (`ddl-auto: validate`).
- Approach: feature by feature (strangler-fig). Progress tracked in `docs/progress.md`.

## 3. Repository layout
| Folder | Purpose |
|---|---|
| `struts2-app/` | Original app – READ ONLY reference |
| `spring-boot-api/` | New Spring Boot API |
| `ui-app/` | New React UI |
| `docs/` | inventory.md, api-contract/, progress.md, decisions.md |

## 4. Tech stack
| | Legacy | New |
|---|---|---|
| Backend | Struts 2.x, Java 8, JDBC/Hibernate | Spring Boot 4.2, Java 21, Spring Data JPA |
| UI | JSP + Struts tags | React 18 + TypeScript, React Router, React Query |
| Database | MySQL 8.0, InnoDB, utf8mb4 – database `employee_management` (unchanged) | same |

## 5. Database (existing – do not modify)
| Table | PK | Relationships |
|---|---|---|
| `address` | `addr_id` (auto) | referenced by `employee.emp_address_id` |
| `employee` | `emp_id` (auto) | `emp_address_id` → `address`; referenced by `certificate`, `manager` |
| `certificate` | `cert_id` (auto) | `cert_employee_id` → `employee` |
| `manager` | `mngr_id` (= `emp_id`, not auto) | `mngr_id` → `employee` |

JPA mapping notes:
- `manager` shares the employee's primary key → map with `@OneToOne` + `@MapsId`.
- One address can be shared by several employees → `@ManyToOne` from `Employee`.
- `*_creation_date` / `*_update_date` are set by MySQL defaults → map with `insertable = false, updatable = false`.
- `*_creation_user` / `*_update_user` are filled from the logged-in user, the same way the legacy app does it.
- `emp_salary` and `mngr_allowance` are `DOUBLE` → map as `Double` (changing to `BigDecimal` breaks `validate`).
- `*_active` is `TINYINT(1)` → map as `Boolean`. `manager` has no active flag.
- Delete = set active flag to 0, unless the legacy code does a real delete (check first).
- Foreign keys are `RESTRICT`: an address or employee that is still referenced cannot be deleted.

## 6. Commands
- Backend: `cd spring-boot-api && ./mvnw verify`
- Frontend: `cd ui-app && npm run dev` / `npm test`

## 7. How to work (every task)
1. Read `docs/progress.md`.
2. One feature per task. Plan first and wait for my approval.
3. Read ALL legacy files for the feature (struts.xml entry, Action, validation XML, JSP, DAO).
4. Implement backend + frontend, write tests, run them.
5. Update `docs/progress.md`.

## 8. Golden rules
- Never edit `struts2-app/`.
- Preserve behavior: business rules, validations, messages, calculations.
- No new features or "improvements" during migration – note ideas in `docs/decisions.md`.
  Known schema issues (CPR not unique, `DOUBLE` for money, stored age, no reporting line,
  nullable required fields) are already listed in the project overview: log them, don't fix them.
- If legacy behavior is unclear, ask – don't guess.
- Detailed conventions: `.claude/rules/backend.md`, `.claude/rules/frontend.md`.