
USE javapos;

INSERT INTO users(username, password_hash, full_name, role)
VALUES
('admin', SHA2('admin123',256),
 'System Administrator', 'ADMIN'),

('cashier', SHA2('cashier123',256),
 'Default Cashier', 'CASHIER');

INSERT INTO products
(barcode, product_name, category, price, stock, reorder_level)
VALUES
('1001', 'Notebook', 'School Supplies', 45.00, 50, 10),
('1002', 'Ballpen', 'School Supplies', 15.00, 100, 20),
('1003', 'USB Flash Drive', 'Accessories', 350.00, 25, 5);
