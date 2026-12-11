# Legacy Inventory — Struts 2 App (`struts2-app/`)

Written for: developers planning the Spring Boot + React migration.

Scope of this analysis: every file under `struts2-app/src/main/` and `struts2-app/sample.sql`, read in full. No code was changed. Behavior was read from source; nothing was run against a live TomEE/MySQL instance, so runtime URLs and HTTP behavior are marked "to confirm" where it matters.

---

## 0. Headline findings

- **The legacy app implements only Manager Management.** There is no employee CRUD, no standalone address or certificate pages, no reports, and no login. The root `CLAUDE.md` and `docs/EmployeeManagementSystem.md` describe a larger system. See section 7.
- **Saving a manager always fails.** `ManagerAction.saveManager()` has `System.out.println(5/0);` as its first statement. The DAO save path (`persist`/`merge`, address and certificate audit, cascade) is never reached. See section 6, item 1.
- **There is no server-side validation at all.** All validation is client-side JavaScript in `js/common.js`. See section 3.
- **There is no authentication or authorization.** Audit user is hard-coded to `"Test"`. See section 5.
- **Deactivating a manager deactivates the employee.** A manager has no active column of its own; the flag is `emp_active`. See section 4.

---

## 1. Actions

Struts config: there are **no action mappings in `struts.xml`**. `struts.xml` only defines the `default` package (namespace `/`), the interceptor stack, and the global `layout` result (`type="tiles"`). All action names and results come from `@Action` / `@Results` annotations on `ManagerAction` (Convention plugin).

Class-level `@Action("manager")`. Public URL pattern is derived by the Convention plugin from these annotations — **to confirm at runtime**.

Interceptor stack (package default `employeeStack`): `ejb` (EJBInterceptor) → `exception` (ExceptionInterceptor) → `defaultStack` (includes prepare, params, validation, workflow). Every action must extend `CommonAction`, because `ExceptionInterceptor` casts to it.

| # | Method | `@Action` name | Triggered from | Calls | Result(s) |
|---|---|---|---|---|---|
| 1 | `searchManagers()` | `/` | Search button, paging buttons, Rows select, form default on `managers-list.jsp` (`<s:form action="/">`) | `managerBean.searchManagers`, `managerBean.getManagerCount` | `layout` (page = `/managers-list.jsp`) |
| 2 | `updateManagerActive()` | `updateManagerActive` | Confirm button in activation modal on `managers-list.jsp` (JS sets form action) | `managerBean.updateManagerActive` | `toSuccessUpdateManagerActive` → **redirect** to `toSuccessUpdateManagerActive` with params `manager.id`, `manager.active` |
| 3 | `toSuccessUpdateManagerActive()` | `toSuccessUpdateManagerActive` | Redirect target of #2 (GET) | `searchManagers()` | Adds action message ("…activated/deactivated successfully"), then `layout` |
| 4 | `toAddManager()` | `toAddManager` | "Add" button in list header | — (new `Manager()`) | `layout` (page = `/save-manager.jsp`) |
| 5 | `toEditManager()` | `toEditManager` | "Edit" link per row: `toEditManager?manager.id=%{id}` | `managerBean.getManager` | `layout` (page = `/save-manager.jsp`) |
| 6 | `saveManager()` | `saveManager` | "Add Manager"/"Update Manager" → confirm button in `confirmModal` on `save-manager.jsp` | `managerBean.saveManager` — **never reached** (see §6.1) | `toSuccessSaveManager` → **redirect** with params `id`, `manager.id` |
| 7 | `toSuccessSaveManager()` | `toSuccessSaveManager` | Redirect target of #6 (GET) | `searchManagers()` | Adds action message ("Manager #n has been added/updated successfully"), then `layout` |

Notes:
- Actions #3 and #7 are GET-reachable endpoints. Their state comes from URL params, so any caller can request them directly. They change nothing in the database.
- `CommonAction.toPage(jsp)` stores the page in the session. `toSessionPage()` re-renders the stored page after an exception (§5).

---

## 2. JSPs and tiles

Template: `WEB-INF/tiles.xml` defines `layout` → `/layout.jsp` with `header` (`/header.jsp`), `page` (`S2:page`, set from session), `footer` (`/footer.jsp`).

| File | What it shows / does |
|---|---|
| `layout.jsp` | HTML shell. Title and heading text "Manager Management". Loads jQuery 3.6.1, Bootstrap 5.1.3 (JS + CSS) and a Wikimedia icon **from public CDNs**. Renders `actionMessages[0]` as a green alert and `actionErrors[0]` as a red alert (only the first of each is shown). Empty `#alert` div used by client validation. Loads `js/common.js`. |
| `header.jsp` | Empty. |
| `footer.jsp` | Empty. |
| `managers-list.jsp` | **Manager Management** page. See below. |
| `save-manager.jsp` | **Add Manager / Edit Manager** form. See below. |

### 2.1 `managers-list.jsp`

- **Manager Search** card (form fields, names are `managerSearch.*`):
  - `id` (Id), `cpr` (Cpr), `name` (Name), `age` (Age), `email` (Email), `gender` (Gender), `mobile` (Mobile), `salary` (Salary)
  - `address.id` (Address Id), `address.building`, `address.road`, `address.block`, `address.city` (Address City)
  - `address.active` (Address Active: select Active / Yes / No)
  - `degree` (Degree), `allowance` (Allowance)
  - `active` (Active: select Active / Yes / No)
  - Search button: `onclick="first(); return isValidForm();"`
- **Manager List** table, columns in order: `#`, Id, Cpr, Name, Age, Email, Gender, Mobile, Salary, Address Id, Address Building, Address Road, Address Block, Address City, Degree, Allowance, Active (`Yes`/`No`), Creation Date, Creation User, Update Date, Update User, actions.
  - Row actions: **Edit** (always); **Activate** if `!active`, **Deactivate** if `active` (both open the activation modal).
  - Header: **Add** button.
- **Footer**: First / Previous (shown if `pageNo != 1`), Rows select `{3, 5, 10, 15, 20}` (onchange submits), `Total: totalRows`, `Page pageNo of pageCount`, Next / Last (shown if `pageNo != pageCount`).
- **Hidden fields**: `managerSearch.pageNo`, `managerSearch.pageCount`, `manager.id`, `manager.active`.
- **Activation modal** (`#activationModal`): title "Activate Manager" / "Deactivate Manager"; body "Are you sure to activate Manager" / "Are you sure to deactivate Manager"; button "Activate" / "Deactivate".

### 2.2 `save-manager.jsp`

- Heading: "Add Manager" (if `manager.id == null`) or "Edit Manager".
- **Manager Details** card: `manager.cpr` (Cpr, required), `manager.name` (Name, required), `manager.age` (Age), `manager.email` (Email), `manager.gender` (Gender), `manager.mobile` (Mobile), `manager.salary` (Salary), `manager.degree` (Degree), `manager.allowance` (Allowance).
- **Address Details** card: `manager.address.building`, `manager.address.road`, `manager.address.block` (required class), `manager.address.city` (Address City, required).
- **Certification List** table (`#certificateList`): per row `manager.certificates[i].title` (required class), `.year`, hidden `.id`, hidden `.active`. Rows added/removed client-side with `addCertificate()` / `deleteCertificate()` in the page script. Only certificates with `active == true` are rendered.
- Buttons: "Add Manager" / "Update Manager" (opens confirm modal via `submitForm()`), "Close" (→ `/`).
- Confirm modal: "Are you sure to add Manager" / "Are you sure to update Manager"; button "Add" / "Update".
- Hidden: `manager.id`, `manager.address.id`.
- **Not posted by this form:** `manager.active`, `manager.creationUser`, `manager.creationDate`, `manager.address.active`, address creation fields, certificate creation fields. This matters for §6.6.

---

## 3. Validation rules and messages

### 3.1 Server-side: none

- No `validation.xml`, no `@RequiredStringValidator`-style annotations, no `addFieldError` calls.
- `ManagerAction.validate()` adds **no errors**. It only nulls out empty filter values (see §6.3).
- `BusinessException` is defined but **never thrown** (the only usage is commented out in `saveManager`: "Cannot save this manager due to some requirements").
- DB allows NULL in almost every column; nothing on the server prevents it.

### 3.2 Client-side (`js/common.js`) — the only real validation

The script runs on every `input` event and on page load (`isValidForm()` at the end of the file). Rules are selected by **CSS class** or attribute, so they also apply to the **search** fields that share those classes.

| Trigger (class / attribute) | Rule | Message (`{p}` = input's `placeholder`) | Fields it applies to |
|---|---|---|---|
| `required` attribute or class `required` | Value must not be empty | `Please enter {p}` | Save: Cpr (class), Name (attr), Address Block (class), Address City (attr), Certificate Title (class, new rows too) |
| class `name` | Trimmed value must have **more than 2** space-separated tokens (≥ 3) | `{p} should contain three tokens` | Save: Name. **Search: Name** (blocks search for 1–2 word names) |
| class `mobile` | Must start with `3` or `6` | `{p} should start with 6 or 3` | Save: Mobile. **Search: Mobile** |
| class `mobile` | Length must be exactly 8 | `{p} should contain 8 digits` | Save: Mobile. **Search: Mobile** |
| class `cpr` | Length must be exactly 9 | `{p} should contain 9 digits` | Save: Cpr. **Search: Cpr** |
| `type="email"` or class `email` | Must match an e-mail regex | `{p} is not valid` | Save: Email. **Search: Email** |

Keypress filter (also in `common.js`): for `type="number"` and `type="tel"` inputs, only control keys and digits 0–9 are accepted. Consequences:
- Salary and Allowance (`type="number"`) can only be typed as **whole numbers** (no `.` or `-`), even though the DB stores `DOUBLE`.
- Cpr, Mobile, Id, Age, Degree, Address numbers, and Certificate Year accept digits only.

The Search button is `onclick="… return isValidForm();"`, so search is blocked while any client rule fails.

HTML `maxlength` attributes (client-only, not enforced server-side):

| Field | maxlength | Field | maxlength |
|---|---|---|---|
| Id / Address Id / Building / Road / Block / Degree (search) | 10 | Email | 255 |
| Cpr | 9 | Gender | 1 |
| Name | 255 | Mobile | 8 |
| Age | 2 | Salary | 17 |
| Address City | 100 | Allowance | 10 |
| Certificate Title | 200 | Certificate Year | 10 |

Note: `maxlength="10"` on Id, Address Building/Road/Block, Degree and Allowance is looser than the DB column sizes for some fields; these have not been checked against the schema.

### 3.3 Messages shown to the user (server-generated)

| Source | Text | Reachable? |
|---|---|---|
| `updateManagerActive` success | `Manger {id} has been activated successfully` / `…deactivated successfully` (note typo "Manger") | Yes |
| `saveManager` success | `Manager #{id} has been added successfully` / `…updated successfully` | **No** (save always throws) |
| `ExceptionInterceptor` (any non-`BusinessException`) | `Some error occur while processing` | Yes — currently for every save |
| `ExceptionInterceptor` (`BusinessException`) | exception message | Never thrown |

---

## 4. DAOs, entities and tables

Layering: `ManagerAction` → `ManagerBean` (`@Stateless @LocalBean`, gets `EntityManager` via `@PersistenceContext` setter) → `ManagerDao` (plain class, constructed in the setter, holds all JPA logic).

Persistence unit `MY_PERSISTENCE_UNIT`: JTA, `jdbc/mysql`, `MySQL8Dialect`, SQL logging on.

### 4.1 Tables used

| Table | Entity | Columns used | Access |
|---|---|---|---|
| `manager` | `Manager` (JOINED subclass of `Employee`, `@PrimaryKeyJoinColumn(mngr_id)`) | `mngr_id`, `mngr_degree`, `mngr_allowance`, `mngr_creation_date/user`, `mngr_update_date/user` | search, count, find, persist/merge |
| `employee` | `Employee` (root, `@Inheritance(JOINED)`) | `emp_id`, `emp_cpr`, `emp_name`, `emp_age`, `emp_email`, `emp_gender`, `emp_mobile`, `emp_salary`, `emp_address_id`, `emp_active`, `emp_creation_date/user`, `emp_update_date/user` | search, count, find, merge, bulk update |
| `address` | `Address` (`@ManyToOne` from `Employee`, cascade ALL, EAGER) | `addr_id`, `addr_building`, `addr_road`, `addr_block`, `addr_city`, `addr_active`, `addr_creation_date/user`, `addr_update_date/user` | inner-joined in search; cascade on save |
| `certificate` | `Certificate` (`@ManyToOne` to `Employee`, LAZY; `Employee.certificates` OneToMany, EAGER, cascade ALL) | `cert_id`, `cert_employee_id`, `cert_title`, `cert_year`, `cert_active`, `cert_creation_date/user`, `cert_update_date/user` | loaded with the manager; cascade on save |

Metamodel: `Manager_`, `Employee_`, `Address_`, `Certificate_` are hand-written `@StaticMetamodel` classes. `Manager_` extends `Employee_`, so `Manager_.active`, `Manager_.id`, `Manager_.name`, etc. resolve to `Employee` fields.

### 4.2 DAO methods

| Method | What it does |
|---|---|
| `searchManagers(Manager search)` | Criteria query on `Manager` with **inner join** to `address` (`manager.join(Manager_.address)`). Adds one `equal` predicate per non-empty search field (see below). `ORDER BY emp_id ASC`. `setFirstResult(offset)`, `setMaxResults(rowCount)`. |
| `getManagerCount(Manager search)` | Same predicates, `COUNT(mngr_id)`, same inner join. Sets `search.totalRows`. Returns the same `search` object. |
| `getManager(Manager m)` | `entityManager.find(Manager.class, m.getId())`. |
| `saveManager(Manager m)` | Address: if `address.id == null` → set `addr_active=true`, creation user `"Test"`, creation date now; else set update user/date. Certificates: for each (`null` entries skipped) set `employee = manager`; new → active true, creation fields; existing → update fields. Manager: if `id == null` → active true, creation fields, `persist`; else update fields and `merge`. Returns `manager`. **Unreachable today** (§6.1). |
| `updateManagerActive(Manager m)` | JPA **bulk** `CriteriaUpdate<Manager>`: `SET emp_active = m.active WHERE emp_id = m.id`. Does **not** set any audit columns. Returns `m` unchanged. |
| `isNotEmpty(Object)` (static) | `true` only if non-null, non-blank, and not the string `"0"`. |

Search predicates applied (each only when value is `isNotEmpty`):
- Manager/Employee fields: id, cpr, name, age, email, gender, mobile, salary, active, creationDate, creationUser, updateDate, updateUser.
- Manager fields: degree, allowance.
- Address fields (via inner join): id, building, road, block, city, active, creationDate, creationUser, updateDate, updateUser.
- All predicates are **equality** (`builder.equal`). Name, email, city, gender and the rest are **exact match**, not "contains".
- `active` predicate is added **twice** (harmless duplicate).

---

## 5. Login, session and audit user

- **No login.** There is no authentication, no `security-constraint` in `web.xml`, no filter other than Struts, no login page, no role check. Anyone who can reach the server can view and change managers. (CLAUDE.md says the app is internal-network only; the overview's §3.8 expects login and roles. Neither exists in the legacy code.)
- **Audit user is hard-coded** to the string `"Test"` in every `saveManager` and `updateManagerActive` path that sets audit fields (only the DAO's `saveManager` sets them; `updateManagerActive` sets none).
- **Session** is used for one thing: the `page` attribute set by `CommonAction.toPage()`, read by `toSessionPage()` after an exception. If no page was stored yet, `page` is `null`.
- **Action messages/errors** are Struts session-scoped messages, shown on the next rendered page.
- No explicit session timeout in `web.xml` (container default).
- Struts `devMode=true` is set in `struts.xml` (verbose errors in dev mode).

---

## 6. Hidden logic, traps and surprises

Items marked **[decision]** need a user decision before migration (CLAUDE.md: if legacy behavior is unclear, ask).

1. **`System.out.println(5/0);` in `saveManager()` — [decision].** Always throws `ArithmeticException` before anything else runs. ExceptionInterceptor turns it into "Some error occur while processing" and re-renders the form. The DAO save logic is dead code in practice. Note the CLAUDE.md states this is a debug line and should be removed when fixing save. Whether the migrated save should work is a product decision, not something to infer.
2. **Silent exception swallowing.** `ExceptionInterceptor` catches every `Exception` and shows only a generic message. It does **not** log, so stack traces are lost. Any non-business failure is invisible in logs unless Hibernate/TomEE logs catch it.
3. **`ManagerAction.validate()` changes search input.** It reads the raw request parameters `managerSearch.active` and `managerSearch.address.active`. If they are empty, it sets the corresponding search value to `null`, so the "Active" dropdown's "Active" option means "no filter". It also creates an empty `Address` object on the search if absent. Because `validate()` runs for every action, this also runs on `saveManager` and `updateManagerActive`.
4. **Redirect-after-action pattern.** `updateManagerActive` and `saveManager` redirect with state in the URL (`manager.id`, `manager.active`, `id`). The success pages are plain GET endpoints (see §1 notes). A migrated API should not copy this pattern unchanged; the messages must still be shown, though.
5. **Shared address is updated in place — [decision].** When `manager.address.id` is present, the DAO updates the `address` row, not a new one. Per overview BR-03, one address can be shared by several employees, so editing one manager's address changes it for everyone who shares it. Preserve or change?
6. **Edit could null out unposted fields — [decision, latent].** On update, `merge()` copies the whole detached `Manager`. Fields the form does not post (`manager.active`, `manager.creationUser`, `manager.creationDate`, address `active` and creation fields, certificate creation fields) arrive as `null`. A fixed save would likely write `NULL` into `emp_active` (which would deactivate the employee), `emp_creation_*`, `addr_active`, and similar columns. This is currently masked by item 1. Confirm intended behavior before fixing save.
7. **Audit field shadowing in `Manager`.** `Manager` re-declares `creationDate`, `creationUser`, `updateDate`, `updateUser` on the `mngr_*` columns. It overrides `getCreationUser`/`getUpdateDate`/`getUpdateUser` (`mngr_*`) but **not** `getCreationDate()`, which therefore returns `Employee`'s `emp_creation_date` field (checked in `Manager.java` and `Employee.java`). So the list's "Creation Date" column shows `emp_creation_date` for managers, not blank. The `mngr_creation_date` field is only written by the unreachable `saveManager` path (§6.1), so it is not read for display. Still to confirm in a legacy run (request V-17 in `docs/legacy-verification.md`). The earlier wording "appears blank" was wrong and is corrected here.
8. **Deactivating a manager deactivates the employee.** `Manager` has no `active` column; `active` is inherited from `Employee` → `emp_active`. Activate/Deactivate changes the employee row. `manager` has no `*_active` column, matching CLAUDE.md §5 and the overview.
9. **Bulk update skips audit.** `updateManagerActive` uses a JPA bulk update, so `emp_update_user/date` and `mngr_update_user/date` are not touched, unlike the rest of the app's convention.
10. **Search quirks (preserve or ask):**
    - Inner join on `address` means managers with no address are **excluded** from search results and counts.
    - Values equal to the string `"0"` are treated as "no filter" (`isNotEmpty`). Searching for id 0, degree 0, allowance 0, etc. is impossible.
    - Name, email, city, gender are exact-match.
    - The client-side name rule (three tokens) and mobile/CPR/email rules also block **search** input.
11. **Salary/Allowance cannot be typed with decimals in the UI** (keypress filter), though the DB column is `DOUBLE` and the overview recommends `DECIMAL`.
12. **Allowance is not derived from degree.** Overview BR-14 says degree drives allowance (2 → 300, 3 → 600 in sample data). The legacy code stores whatever is typed. No total-pay calculation exists.
13. **Certificates in the edit form.** Certificates are only editable inside the manager form.
    - Removing an existing certificate hides its row and sets its hidden `active` to `false`. Removing an unsaved row deletes it from the DOM.
    - Row indices are renumbered in JS after add/remove (`manager.certificates[i]`), so binding depends on DOM order.
    - Inactive certificates are not rendered at all, so they are not posted back.
14. **Debug output.** `ManagerAction.prepare()` prints the injected bean to stdout (`System.out`). `ManagerDao`/`Manager` leave some `main`-style and commented code behind (`Manager_.main` prints a type).
15. **Typo in user-visible text:** "Manger" (should be "Manager") in the activation message.
16. **Hard-coded `"Test"` audit user** everywhere audit fields are written (see §5).
17. **Runtime CDN dependency.** jQuery, Bootstrap, and a Wikimedia icon load from public internet CDNs. On an internal network without internet access the UI will render unstyled and the JS will not run, which also disables all client validation.
18. **Paging edge:** `pageCount` is `ceil(totalRows/rowCount)`, so with zero rows it is `0`. The Next/Last buttons still render (`pageNo != pageCount`).

---

## 7. Feature grouping and scope gap

### 7.1 What the legacy app actually contains

| Feature | Present in legacy code? | Where |
|---|---|---|
| Manager list / search / paging | **Yes** | `searchManagers`, `managers-list.jsp` |
| Manager activate / deactivate | **Yes** (works) | `updateManagerActive`, `toSuccessUpdateManagerActive` |
| Manager add / edit (incl. address and certificates) | **UI yes, save broken** | `toAddManager`, `toEditManager`, `saveManager`, `save-manager.jsp` |
| Address management (standalone) | No — only nested in manager form | `save-manager.jsp` Address Details |
| Certificate management (standalone) | No — only nested in manager form | `save-manager.jsp` Certification List |
| Employee management (non-manager) | **No** | — |
| Reports (headcount, payroll, certificate stats) | **No** | — |
| Login / roles | **No** | — |

### 7.2 Migration grouping (proposed)

- **F1 — Manager list and search (read-only).** Simplest: GET, paging, count, filters. Covers entities `Manager`/`Employee`/`Address`, inner join, the search semantics in §6.10.
- **F2 — Manager activate / deactivate.** One bulk update on `emp_active`. Covers §6.8 and §6.9.
- **F3 — Manager add / edit with nested address and certificates.** Blocked on §6.1 and §6.5–6.6. Certificates and address are sub-parts of this feature, not separate features in the legacy app.
- **F4+ — Features described in the overview but absent from legacy:** employee CRUD, standalone address, standalone certificate, reports, login/roles. These need a scope decision (§8).

### 7.3 Suggested order, simplest first

1. **F1** Manager list + search (read-only).
2. **F2** Manager activate / deactivate.
3. **F3** Manager add / edit — **only after** the §8 decisions are answered.
4. Any F4+ feature, once scope is confirmed.

Per CLAUDE.md, each feature needs its own plan and approval before implementation.

---

## 8. Decisions needed from the user

1. **Save (`5/0`):** Should the migrated save work? If so, what does "working" mean given §6.5 and §6.6? Preserve the current failure, or implement the intended save?
2. **Scope:** Is the legacy app only Manager Management, or do employee, standalone address, certificate, reports, and login exist in another codebase that should also be migrated?
3. **Shared address:** Keep "edit updates the shared address row" (§6.5)?
4. **Search rules:** Keep the three-token name rule, mobile/CPR/email format rules, exact-match semantics, and the "0 means no filter" behavior on the search form (§6.10)?
5. **Login/roles:** The overview expects login and role-based salary visibility; the legacy app has neither. Is this a new requirement, or out of scope for this migration? This decides what replaces the hard-coded `"Test"` audit user.
6. **Deactivate:** Confirm that deactivating a manager should set `emp_active = 0` on the employee, as legacy does (§6.8).

---

## 9. Other notes (from the code and the project `CLAUDE.md` files)

- **Folder names in this request don't match the repo.** The request said `legacy-struts2/`; the actual folder is `struts2-app/`. The new API folder is `spring-boot-api/`. The root `CLAUDE.md` now uses this name (resolved).
- **No `struts.xml` action mappings exist.** Section 7 step "struts.xml entry" from the root `CLAUDE.md` does not apply. Routes come from annotations on `ManagerAction`.
- **`pom.xml` compiler conflict:** properties say Java 21, but `maven-compiler-plugin` config sets 11, and the plugin config wins.
- **`sample.sql` is PostgreSQL syntax** (`serial`, `drop schema public cascade`) and will not run on MySQL unchanged.
- **Runtime namespace:** `javax.*` (not `jakarta.*`), TomEE 8 class of runtime.
- **Sample data:** the same two people (Hasan, Fatima) with the same CPR appear five times each; one employee has `age = 12` (matches overview observations). Manager degree/allowance pairs follow the 2→300, 3→600 pattern.
- **`log4j2.xml`** turns off `com.opensymphony.xwork2` and `org.apache.struts2` logging, which hides framework errors.

---

## 10. Endpoints to confirm at runtime

These could not be verified from source alone:

- Exact public URLs of actions #1–#7 (Convention plugin mapping of `@Action("/")` at method level, and of the class-level `manager` prefix).
- Whether `HttpParameters.get(...)` returns a non-null object when the parameter is absent (affects `validate()` item 3).
- Whether the `Manager` audit-field shadowing (§6.7) shows blank "Creation Date" for managers in a real run.
- Whether `updateManagerActive`'s bulk update on a JOINED subclass updates `employee` only, or also touches `manager`, under Hibernate on TomEE.
