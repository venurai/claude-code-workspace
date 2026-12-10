# Employee Management System — Project Overview

## 1. Project Description

The **Employee Management System** is a relational database application (MySQL 8.0, InnoDB, `utf8mb4`) for keeping an organization's core HR records. It stores employees' personal and contact details, their residential addresses, the professional certificates they hold, and extra details for employees who hold a manager position.

Employees are identified by a **CPR** (national ID) number, and addresses are recorded as **Building / Road / Block / City**.

Every table carries **audit columns** (who created/updated a record and when) and most carry an **active flag**, so records are deactivated rather than physically deleted.

### Entities at a glance

| Table | Purpose | Key | Relationships |
|---|---|---|---|
| `address` | Residential address of an employee | `addr_id` (auto) | Referenced by `employee` |
| `employee` | Core employee record | `emp_id` (auto) | → `address`; referenced by `certificate` and `manager` |
| `certificate` | Professional certifications earned by an employee | `cert_id` (auto) | → `employee` |
| `manager` | Extra details for employees who are managers | `mngr_id` (= `emp_id`) | → `employee` (1-to-1 specialization) |

### Entity relationships

```
address 1 ──── 0..* employee
employee 1 ──── 0..* certificate
employee 1 ──── 0..1 manager
```

```mermaid
erDiagram
    ADDRESS ||--o{ EMPLOYEE : "houses"
    EMPLOYEE ||--o{ CERTIFICATE : "holds"
    EMPLOYEE ||--o| MANAGER : "may be"

    ADDRESS {
        int addr_id PK
        int addr_building
        int addr_road
        int addr_block
        varchar addr_city
        tinyint addr_active
    }
    EMPLOYEE {
        int emp_id PK
        int emp_cpr
        varchar emp_name
        smallint emp_age
        varchar emp_email
        char emp_gender
        int emp_mobile
        double emp_salary
        int emp_address_id FK
        tinyint emp_active
    }
    CERTIFICATE {
        int cert_id PK
        int cert_employee_id FK
        varchar cert_title
        int cert_year
        tinyint cert_active
    }
    MANAGER {
        int mngr_id PK "FK to employee"
        int mngr_degree
        double mngr_allowance
    }
```

---

## 2. Main Business Rules

### 2.1 Rules enforced by the schema

| # | Rule | Enforced by |
|---|---|---|
| BR-01 | Each employee is uniquely identified by a system-generated employee ID. | `pk_emp_id`, `AUTO_INCREMENT` |
| BR-02 | An employee may be linked to **at most one** address; the address must already exist. | `fk_address_id` |
| BR-03 | One address record may be shared by several employees (e.g. family members at the same home). | No unique constraint on `emp_address_id` |
| BR-04 | An employee can hold **zero or many** certificates; each certificate belongs to one existing employee. | `fk_employee_id` |
| BR-05 | A manager **must be an existing employee** — the manager ID *is* the employee ID (1-to-1 specialization / "is-a" relationship). | `pk_mngr_id` + `fk_mngr_id` |
| BR-06 | An employee can have **at most one** manager record. | `mngr_id` is the primary key |
| BR-07 | An address cannot be removed while an employee still references it; an employee cannot be removed while certificates or a manager record reference it. | Foreign keys (default `RESTRICT`) |
| BR-08 | New addresses, employees and certificates are **active by default**. | `*_active DEFAULT 1` |
| BR-09 | Records are **soft-deleted** by setting the active flag to 0 instead of being deleted. | `*_active` columns |
| BR-10 | The creation date is stamped automatically on insert; the update date is refreshed automatically on every change. | `DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP` |
| BR-11 | The user who created/last updated each record is recorded (max 20 characters). | `*_creation_user`, `*_update_user` |

### 2.2 Rules implied by the data (should be enforced by the application)

| # | Rule |
|---|---|
| BR-12 | Gender is a single-character code: `M` (Male) or `F` (Female). |
| BR-13 | A manager's total compensation = employee salary (`emp_salary`) + manager allowance (`mngr_allowance`). |
| BR-14 | Manager **degree** (grade/level) drives the allowance — in the sample data, degree 2 → 300 and degree 3 → 600. |
| BR-15 | Each certificate records the year it was obtained (`cert_year`). |
| BR-16 | The CPR number should be unique per person, and the mobile number should be a valid 8-digit local number. |
| BR-17 | Employees should meet a minimum legal working age (e.g. 18). |

---

## 3. Feature List

### 3.1 Employee Management
- Add a new employee with CPR, name, age, gender, email, mobile and salary.
- Link the employee to an address.
- View / search employees by ID, CPR, name, email, mobile or gender.
- Edit employee details and salary.
- Deactivate / reactivate an employee (soft delete).
- List active vs. inactive employees.

### 3.2 Address Management
- Create, edit and deactivate addresses (Building, Road, Block, City).
- Assign or change an employee's address.
- Look up employees living in a given city or block.

### 3.3 Certificate Management
- Add one or more certificates to an employee (title + year).
- View an employee's certificates in chronological order.
- Edit or deactivate a certificate.
- Search employees by certificate title (e.g. "who is certified in Java?").

### 3.4 Manager Management
- Promote an existing employee to manager (assign degree and allowance).
- Update a manager's degree and allowance.
- Demote a manager (remove the manager record).
- List all managers with their degree, allowance and total pay.

### 3.5 Payroll & Compensation
- Calculate total monthly pay (salary + allowance for managers).
- Total payroll cost by city, gender or manager degree.
- Salary range and average-salary reports.

### 3.6 Reports & Dashboards
- Employee headcount (total, active, by gender, by city).
- Certificate statistics (most common certifications, certificates per year).
- Manager distribution by degree.
- Full employee profile: personal data + address + certificates + manager details.

### 3.7 Auditing & Data Governance
- Track who created and last modified every record, and when.
- Audit-trail report of recent changes.
- Soft-delete support to preserve history.

### 3.8 Security & Access (application layer)
- User login; logged-in username is written to `*_creation_user` / `*_update_user`.
- Role-based access (e.g. HR admin vs. read-only viewer), with salary/allowance visible only to authorized roles.

---

## 4. Observations & Recommended Improvements

| Area | Observation | Recommendation |
|---|---|---|
| Duplicate data | Sample data inserts the same 2 people (Hasan, Fatima) 5 times each with the same CPR. | Add `UNIQUE (emp_cpr)` and, if needed, `UNIQUE (emp_email)`. |
| Age | Stored age (one sample employee is 12) goes stale and allows minors. | Store `emp_birth_date DATE` and calculate age; add a minimum-age check. |
| Money columns | `emp_salary` and `mngr_allowance` use `DOUBLE`, which has rounding errors. | Use `DECIMAL(10,3)` or `DECIMAL(10,2)`, depending on the currency. |
| Mobile / CPR | Stored as `INT` — loses leading zeros and limits international numbers. | Use `VARCHAR(15)` for mobile and `CHAR(9)` for CPR. |
| Gender | Any character is accepted. | `CHECK (emp_gender IN ('M','F'))`. |
| Manager table | No `mngr_active` flag, unlike other tables. | Add `mngr_active` for consistency. |
| Reporting line | No column showing who reports to whom; every sample employee is a manager. | Add `emp_manager_id` (FK to `manager.mngr_id`) to model the reporting hierarchy. |
| Missing entities | No departments, job titles, hire date or leave records. | Consider `department`, `job_title`, `emp_hire_date`, and a `leave` table. |
| Certificate year | No range validation. | `CHECK (cert_year BETWEEN 1950 AND YEAR(CURDATE()))` enforced in app or trigger. |
| Mandatory fields | Almost every column is nullable (name, CPR, city…). | Add `NOT NULL` to required fields. |
| Index naming | `fk_employee_id` is a generic constraint name. | Use clear names, e.g. `fk_cert_employee`. |