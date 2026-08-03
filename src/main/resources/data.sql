-- Spring Boot automatically runs this file on startup (after Hibernate
-- creates the tables, because ddl-auto=update runs first).
-- This gives you ready-made test accounts so you don't have to POST
-- new accounts every time you restart the app during your demo.

INSERT INTO accounts (holder_name, balance, version) VALUES ('Alice', 1000.00, 0);
INSERT INTO accounts (holder_name, balance, version) VALUES ('Bob', 500.00, 0);
INSERT INTO accounts (holder_name, balance, version) VALUES ('Charlie', 2000.00, 0);
INSERT INTO accounts (holder_name, balance, version) VALUES ('Diana', 750.00, 0);
