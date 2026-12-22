BEGIN;
TRUNCATE TABLE item, category RESTART IDENTITY;
INSERT INTO category (code, name)
SELECT 'CAT-' || n, 'Catégorie ' || n
FROM generate_series(1, 2000) AS n;
INSERT INTO item (sku, name, price, stock, category_id)
SELECT 'ART-' || n, 'Article ' || n, 1 + n % 999, 1 + n % 50, 1 + (n-1) % 2000
FROM generate_series(1, 100000) AS n;
COMMIT;
ANALYZE category;
ANALYZE item;
