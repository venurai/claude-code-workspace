# classicmodels table reference

Read from the live database on the first run. Expected values are below. If the live schema differs, stop and report the difference.

Java types: `int` → `Integer`, `smallint` → `Short`, `varchar`/`text`/`mediumtext` → `String`, `decimal(10,2)` → `BigDecimal`, `date` → `LocalDate`, `mediumblob` → `byte[]`.

Column names are camelCase in the database. Keep them exactly in `@Column(name = ...)` and use the same names as JSON fields (default, see CLAUDE.md open decisions).

## 1. offices (7 rows)

PK: `officeCode` (varchar(10))

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| officeCode | varchar(10) | NO | String | PK, assigned by the user, not auto |
| city | varchar(50) | NO | String | |
| phone | varchar(50) | NO | String | |
| addressLine1 | varchar(50) | NO | String | |
| addressLine2 | varchar(50) | YES | String | |
| state | varchar(50) | YES | String | |
| country | varchar(50) | NO | String | |
| postalCode | varchar(15) | NO | String | |
| territory | varchar(10) | NO | String | |

Referenced by: `employees.officeCode`. Delete is blocked (409) while employees reference the office.

## 2. productlines (7 rows)

PK: `productLine` (varchar(50))

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| productLine | varchar(50) | NO | String | PK |
| textDescription | varchar(4000) | YES | String | |
| htmlDescription | mediumtext | YES | String | |
| image | mediumblob | YES | byte[] | Excluded by default (open decision) |

Values: `Classic Cars`, `Motorcycles`, `Planes`, `Ships`, `Trains`, `Trucks and Buses`, `Vintage Cars`.

Referenced by: `products.productLine`. Delete is blocked (409) while products reference the line.

## 3. employees (23 rows)

PK: `employeeNumber` (int, not auto-increment: the value is supplied by the caller)

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| employeeNumber | int | NO | Integer | PK |
| lastName | varchar(50) | NO | String | |
| firstName | varchar(50) | NO | String | |
| extension | varchar(10) | NO | String | |
| email | varchar(100) | NO | String | |
| officeCode | varchar(10) | NO | String | FK → offices.officeCode |
| reportsTo | int | YES | Integer | Self-FK → employees.employeeNumber |
| jobTitle | varchar(50) | NO | String | Data contains "Sale Manager (EMEA)" (misspelled). Keep as stored. |

Referenced by: `customers.salesRepEmployeeNumber`, `employees.reportsTo`. Delete is blocked (409) while referenced.

## 4. customers (122 rows)

PK: `customerNumber` (int)

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| customerNumber | int | NO | Integer | PK |
| customerName | varchar(50) | NO | String | |
| contactLastName | varchar(50) | NO | String | |
| contactFirstName | varchar(50) | NO | String | |
| phone | varchar(50) | NO | String | |
| addressLine1 | varchar(50) | NO | String | |
| addressLine2 | varchar(50) | YES | String | |
| city | varchar(50) | NO | String | |
| state | varchar(50) | YES | String | |
| postalCode | varchar(15) | YES | String | |
| country | varchar(50) | NO | String | |
| salesRepEmployeeNumber | int | YES | Integer | FK → employees.employeeNumber |
| creditLimit | decimal(10,2) | YES | BigDecimal | |

Referenced by: `orders.customerNumber`, `payments.customerNumber`. Delete is blocked (409) while orders or payments exist. 24 customers have no orders.

## 5. products (110 rows)

PK: `productCode` (varchar(15))

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| productCode | varchar(15) | NO | String | PK |
| productName | varchar(70) | NO | String | |
| productLine | varchar(50) | NO | String | FK → productlines.productLine |
| productScale | varchar(10) | NO | String | |
| productVendor | varchar(50) | NO | String | |
| productDescription | text | NO | String | |
| quantityInStock | smallint | NO | Short | |
| buyPrice | decimal(10,2) | NO | BigDecimal | |
| MSRP | decimal(10,2) | NO | BigDecimal | Column name is uppercase `MSRP` |

Referenced by: `orderdetails.productCode`. Delete is blocked (409) while order lines exist.

## 6. orders (326 rows)

PK: `orderNumber` (int)

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| orderNumber | int | NO | Integer | PK |
| orderDate | date | NO | LocalDate | |
| requiredDate | date | NO | LocalDate | |
| shippedDate | date | YES | LocalDate | |
| status | varchar(15) | NO | String | Values: `Shipped`, `Resolved`, `Cancelled`, `On Hold`, `Disputed`, `In Process` |
| comments | text | YES | String | |
| customerNumber | int | NO | Integer | FK → customers.customerNumber |

Referenced by: `orderdetails.orderNumber`. Delete is blocked (409) while order lines exist.

## 7. orderdetails (2996 rows)

PK: composite (`orderNumber`, `productCode`). Use `@EmbeddedId` or `@IdClass`.

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| orderNumber | int | NO | Integer | PK, FK → orders.orderNumber |
| productCode | varchar(15) | NO | String | PK, FK → products.productCode |
| quantityOrdered | int | NO | Integer | |
| priceEach | decimal(10,2) | NO | BigDecimal | |
| orderLineNumber | smallint | NO | Short | |

No child tables.

## 8. payments (273 rows)

PK: composite (`customerNumber`, `checkNumber`). Use `@EmbeddedId` or `@IdClass`.

| Column | Type | Null | Java | Notes |
|---|---|---|---|---|
| customerNumber | int | NO | Integer | PK, FK → customers.customerNumber |
| checkNumber | varchar(50) | NO | String | PK |
| paymentDate | date | NO | LocalDate | |
| amount | decimal(10,2) | NO | BigDecimal | |

No child tables.

## Foreign key rules

All foreign keys use `ON DELETE NO ACTION` and `ON UPDATE NO ACTION`. The API must map a blocked delete to 409 with `{ "message": ... }`. It must not cascade deletes.
