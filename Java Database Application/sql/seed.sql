-- =============================================================================
-- Optional Sample Seed Data for Testing and Demo
-- =============================================================================
-- Run after sql/schema.sql:
--   psql -U postgres -d swynex_orders -f sql/seed.sql
-- =============================================================================

INSERT INTO customers (full_name, email, phone)
VALUES
    ('Aarav Sharma', 'aarav.sharma@example.com', '+91-9876543210'),
    ('Priya Nair', 'priya.nair@example.com', '+91-9123456780'),
    ('Rohan Verma', 'rohan.verma@example.com', '+91-9988776655')
ON CONFLICT (email) DO NOTHING;

INSERT INTO orders (customer_id, product_name, quantity, unit_price, total_amount, status, notes)
SELECT c.id, 'Enterprise Cloud Backup License', 2, 149.99, 299.98, 'CONFIRMED', 'Annual renewal'
FROM customers c
WHERE c.email = 'aarav.sharma@example.com'
  AND NOT EXISTS (
      SELECT 1 FROM orders o WHERE o.customer_id = c.id AND o.product_name = 'Enterprise Cloud Backup License'
  );

INSERT INTO orders (customer_id, product_name, quantity, unit_price, total_amount, status, notes)
SELECT c.id, 'Mechanical Developer Keyboard', 3, 85.00, 255.00, 'SHIPPED', 'Express courier'
FROM customers c
WHERE c.email = 'priya.nair@example.com'
  AND NOT EXISTS (
      SELECT 1 FROM orders o WHERE o.customer_id = c.id AND o.product_name = 'Mechanical Developer Keyboard'
  );

INSERT INTO orders (customer_id, product_name, quantity, unit_price, total_amount, status, notes)
SELECT c.id, 'USB-C Docking Station', 1, 129.50, 129.50, 'PENDING', 'Awaiting warehouse confirmation'
FROM customers c
WHERE c.email = 'rohan.verma@example.com'
  AND NOT EXISTS (
      SELECT 1 FROM orders o WHERE o.customer_id = c.id AND o.product_name = 'USB-C Docking Station'
  );
