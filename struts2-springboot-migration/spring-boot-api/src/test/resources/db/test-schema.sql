-- Test schema, applied by Spring Boot (spring.sql.init) to the *_test database.
-- Copied from SHOW CREATE TABLE on the live employee_management schema (verified 2026-12-10):
-- every table and text column uses utf8mb4_unicode_ci. The test database never holds dev data.
-- Tests use only rows they create themselves, inside a transaction that is rolled back.

ALTER DATABASE CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS address (
  addr_id INT NOT NULL AUTO_INCREMENT,
  addr_building INT DEFAULT NULL,
  addr_road INT DEFAULT NULL,
  addr_block INT DEFAULT NULL,
  addr_city VARCHAR(100) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  addr_active TINYINT(1) DEFAULT '1',
  addr_creation_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  addr_creation_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  addr_update_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  addr_update_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (addr_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS employee (
  emp_id INT NOT NULL AUTO_INCREMENT,
  emp_cpr INT DEFAULT NULL,
  emp_name VARCHAR(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  emp_age SMALLINT DEFAULT NULL,
  emp_email VARCHAR(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  emp_gender CHAR(1) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  emp_mobile INT DEFAULT NULL,
  emp_salary DOUBLE DEFAULT NULL,
  emp_address_id INT DEFAULT NULL,
  emp_active TINYINT(1) DEFAULT '1',
  emp_creation_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  emp_creation_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  emp_update_date TIMESTAMP NULL DEFAULT NULL,
  emp_update_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (emp_id),
  KEY fk_address_id (emp_address_id),
  CONSTRAINT fk_address_id FOREIGN KEY (emp_address_id) REFERENCES address (addr_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS manager (
  mngr_id INT NOT NULL,
  mngr_degree INT DEFAULT NULL,
  mngr_allowance DOUBLE DEFAULT NULL,
  mngr_creation_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  mngr_creation_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  mngr_update_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  mngr_update_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (mngr_id),
  CONSTRAINT fk_mngr_id FOREIGN KEY (mngr_id) REFERENCES employee (emp_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS certificate (
  cert_id INT NOT NULL AUTO_INCREMENT,
  cert_employee_id INT DEFAULT NULL,
  cert_title VARCHAR(200) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  cert_year INT DEFAULT NULL,
  cert_active TINYINT(1) DEFAULT '1',
  cert_creation_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP,
  cert_creation_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  cert_update_date TIMESTAMP NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  cert_update_user VARCHAR(20) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (cert_id),
  KEY fk_employee_id (cert_employee_id),
  CONSTRAINT fk_employee_id FOREIGN KEY (cert_employee_id) REFERENCES employee (emp_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
