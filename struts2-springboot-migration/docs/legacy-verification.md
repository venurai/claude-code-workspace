Written for: the user, who runs the legacy app on TomEE and pastes results back.

# Legacy run checklist (manager list, search and activation)

Purpose: confirm the items that `docs/api-contract/manager.yaml` (F1, F2) and `docs/inventory.md` state from source only. Each request ID (V-xx) is referenced from the contract, the inventory or `docs/decisions.md`. Nothing in this file changes the repo.

## Rules for the run

- Run the legacy app from `struts2-app/` as it is. Do not edit anything under `struts2-app/`.
- Use a **copy** database, never `employee_management` itself. Activation writes to the database.
- Point TomEE at the copy with a TomEE config outside the repo. Do not edit `struts2-app/tomee.xml`. Its `jdbc/mysql` resource currently points at `employee_management` with `root`/`root`.

## Steps

1. **Copy the database.** Dump the live schema, then load it into a new schema.
   ```sql
   CREATE DATABASE employee_management_legacy_copy CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
   ```
   ```
   mysqldump -u <user> -p --single-transaction employee_management > legacy_copy.sql
   mysql -u <user> -p employee_management_legacy_copy < legacy_copy.sql
   ```
   Before any test, run `SHOW CREATE TABLE employee;` on the copy and paste the `emp_update_date` line. It decides V-18.

2. **Point TomEE at the copy.** In TomEE's own `conf/tomee.xml` (not the repo's), set the `jdbc/mysql` resource `jdbcUrl` to `jdbc:mysql://localhost:3306/employee_management_legacy_copy?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC`. Keep the same user and password. Start TomEE and deploy the legacy WAR.

3. **Set test data on the copy** (copy only, for V-09, V-10, V-21, V-24):
   ```sql
   -- pick one manager id (M1) and one other manager id (M2) from: SELECT mngr_id FROM manager;
   UPDATE employee SET emp_salary = 0 WHERE emp_id = M1;
   UPDATE manager  SET mngr_allowance = 0 WHERE mngr_id = M2;
   -- V-24 only, run it in its own restore cycle:
   UPDATE employee SET emp_address_id = NULL WHERE emp_id = M3;
   -- V-21 needs an employee with no manager row. Find one (may be none):
   SELECT emp_id FROM employee WHERE emp_id NOT IN (SELECT mngr_id FROM manager) LIMIT 1;
   ```
   Paste the ids you chose.

4. **Find the request URLs.** Open the legacy manager list page in a browser. Open DevTools, Network tab. Click Search once and note the URL and method. Click Deactivate on a row (confirm) and note that URL too. Those are the URLs for curl. The inventory (§10) says they are not confirmed yet.

5. **Reset between groups.** Restore the copy from `legacy_copy.sql` before each activation test (V-18 to V-22), so row states stay comparable. Search-only tests (V-01 to V-17, V-23) do not change data.

6. **Run the search requests with curl** (cookie jar keeps the session):
   ```
   curl -s -c jar.txt -b jar.txt -X POST "<SEARCH_URL>" \
     --data-urlencode "managerSearch.pageNo=1" \
     --data-urlencode "managerSearch.rowCount=10" \
     --data-urlencode "managerSearch.active=0" \
     -o v02.html
   ```
   Then record from the saved HTML: the `Total:` value, the `Page X of Y` text, the rows (Id, Active column), and any red or green alert text. Use `--data-urlencode` for every value. Add or remove `managerSearch.*` pairs per request.

7. **Run the activation requests with curl** (same jar), using the Deactivate/Activate URL and the form fields it posts (`manager.id`, `manager.active`). Record the response message and then the database state (queries in the table).

8. **Browser-only checks:** V-16 (Next and Last with zero rows), V-17 (Creation Date column), V-19 (filters after activation). Take a screenshot of the footer or table and paste the visible values.

9. **Paste back** the table below, one line per V-ID, with the observed result and any SQL output. Use "not run" if you skip one, and say why.

## Requests

Notation: `S` = the search URL from step 4. `A` = the activation URL. "Contract" is what the current `manager.yaml` says, so the result can be compared to it. Use the baseline (V-01) row count as the reference for the "same as baseline" checks.

| ID | Item | Request (legacy) | Record | Contract says |
|---|---|---|---|---|
| V-01 | Baseline, no filters | `S` with `pageNo=1`, `rowCount=10` only | Total, page text, first row ids | Reference |
| V-02 | Boolean `active=0` | `S` with `managerSearch.active=0` | Total; any alert text; Active column values | Same as V-01 (open question) |
| V-03 | Boolean `active=false` | `S` with `managerSearch.active=false` | Total; Active column values | Reference for V-02 |
| V-04 | Boolean `active=true` | `S` with `managerSearch.active=true` | Total; Active column values | Reference |
| V-05 | Boolean `address.active=0` | `S` with `managerSearch.address.active=0` | Total; alert text | Same as V-01 (open question) |
| V-06 | Boolean `address.active=false` | `S` with `managerSearch.address.active=false` | Total | Reference for V-05 |
| V-07 | Integer `id=0` and `id=00` | `S` with `managerSearch.id=0`, then `managerSearch.id=00` | Total each | Same as V-01 for both |
| V-08 | Text `name=0` | `S` with `managerSearch.name=0` | Total | Same as V-01 |
| V-09 | Decimal `salary=0` (after step 3 `M1`) | `S` with `managerSearch.salary=0` | Total; does `M1` appear | Filters: only rows with salary 0 (`M1`) |
| V-10 | Decimal `allowance=0` (after step 3 `M2`) | `S` with `managerSearch.allowance=0` | Total; does `M2` appear | Filters: only rows with allowance 0 (`M2`) |
| V-11 | Blank `salary=` | `S` with `managerSearch.salary=` | Total | Same as V-01 (no filter) |
| V-12 | `pageNo=0` | `S` with `managerSearch.pageNo=0` | Status, alert text, rows shown, Total | Not a clamp. Contract is 400 (x-new) |
| V-13 | `rowCount=21` | `S` with `managerSearch.rowCount=21` | Rows shown, page text | Contract is 400 (x-new) |
| V-14 | Malformed number `id=abc` | `S` with `managerSearch.id=abc` | Status, alert text, Total | Contract is 400 (x-new) |
| V-15 | Malformed boolean `active=abc` | `S` with `managerSearch.active=abc` | Status, alert text, Total | Contract is 400 (x-new) |
| V-16 | Zero rows: Next and Last | `S` with `managerSearch.id=999999` (browser) | Total, page text, which footer buttons show (First, Previous, Next, Last) | Next and Last shown (D-009, D-014) |
| V-17 | Creation Date column for a manager | Browser, list page, any manager row; then `SELECT emp_creation_date, mngr_creation_date FROM employee e JOIN manager m ON m.mngr_id = e.emp_id WHERE e.emp_id = <id>;` | Shown Creation Date vs both SQL columns | Shown value = `emp_creation_date` (inventory §6.7) |
| V-18 | Deactivate a manager | Restore copy. `A` with `manager.id=M1`, `manager.active=false`. Then `SHOW CREATE TABLE employee;` | Message text; `SELECT emp_active, emp_update_user, emp_update_date FROM employee WHERE emp_id=M1;` before/after; `SELECT mngr_update_user, mngr_update_date FROM manager WHERE mngr_id=M1;` before/after; the `emp_update_date` DDL line | Message `Manger M1 has been deactivated successfully`. `emp_active` = 0. Audit columns unchanged in legacy. `emp_update_date` changes only if the DDL has ON UPDATE (decisions D-011) |
| V-19 | Filters after activation | Restore copy. Browser: search with `name` = one manager's name, Search. Click Deactivate on that row, confirm. | Total and rows after the redirect, versus before | Legacy loses filters (unverified). UI keeps them (D-013) |
| V-20 | Activation of unknown id | Restore copy. `A` with `manager.id=999999`, `manager.active=false` | Message text; alert text; DB unchanged | Legacy returns success message (x-new: contract is 404) |
| V-21 | Activation of an employee with no manager row | Restore copy. `A` with the id from step 3 query, `manager.active=false` | Message text; `emp_active` before/after | Legacy returns success message and changes `emp_active` (x-new: contract is 404) |
| V-22 | Activation with `manager.active` missing | Restore copy. `A` with no `manager.active` | Status, alert text, DB unchanged | Contract is 400 (x-new) |
| V-23 | Text equality under the collation | `S` with `managerSearch.name=` set to a manager's name in lower case, then in upper case | Total each | Same rows both times (`utf8mb4_unicode_ci`, D-008) |
| V-24 | Manager with no address is excluded | Restore copy, then step 3 `M3` query. `S` with `pageNo=1`, `rowCount=20` | Whether `M3` is in the list; Total | `M3` not listed (inner join, §6.10) |

## Known differences to keep in mind (not verified here)

- The activation response in legacy is an HTTP redirect with query parameters. The new API returns JSON. Compare the message text and the database state, not the response shape.
- Legacy messages use the typo "Manger". Keep it in the record, do not correct it.
