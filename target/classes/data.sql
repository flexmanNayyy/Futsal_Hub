INSERT INTO fields (name, location, price_per_hour)
SELECT * FROM (SELECT 'Field A' AS name, 'Hub Main Building' AS location, 20.00 AS price_per_hour) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM fields WHERE name = 'Field A');

INSERT INTO fields (name, location, price_per_hour)
SELECT * FROM (SELECT 'Field B' AS name, 'Hub Main Building' AS location, 20.00 AS price_per_hour) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM fields WHERE name = 'Field B');

INSERT INTO fields (name, location, price_per_hour)
SELECT * FROM (SELECT 'Field C' AS name, 'Hub Annex' AS location, 18.00 AS price_per_hour) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM fields WHERE name = 'Field C');

INSERT INTO fields (name, location, price_per_hour)
SELECT * FROM (SELECT 'Field D' AS name, 'Hub Annex' AS location, 18.00 AS price_per_hour) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM fields WHERE name = 'Field D');

-- Default admin account. Login as admin@futsalhub.com / admin123, then use the returned
-- team id as X-Team-Id to call the admin-only field endpoints. Change this password
-- before any real deployment.
INSERT INTO teams (name, email, password, contact_phone, is_admin, created_at)
SELECT * FROM (SELECT 'Admin' AS name, 'admin@futsalhub.com' AS email, 'admin123' AS password,
        NULL AS contact_phone, true AS is_admin, NOW() AS created_at) AS tmp
WHERE NOT EXISTS (SELECT 1 FROM teams WHERE email = 'admin@futsalhub.com');
