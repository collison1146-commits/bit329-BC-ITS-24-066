USE bit329_app;

INSERT INTO roles (code, description)
VALUES
  ('ADMIN', 'Full system and user management access'),
  ('STAFF', 'Standard operational record access')
ON DUPLICATE KEY UPDATE
  description = VALUES(description);

INSERT INTO users (role_id, username, email, password_hash, is_active)
SELECT r.id, 'admin_user', 'admin@example.local', 'REPLACE_WITH_BCRYPT_HASH', 1
FROM roles r
WHERE r.code = 'ADMIN'
ON DUPLICATE KEY UPDATE
  role_id = VALUES(role_id),
  is_active = VALUES(is_active);

INSERT INTO users (role_id, username, email, password_hash, is_active)
SELECT r.id, 'staff_user', 'staff@example.local', 'REPLACE_WITH_BCRYPT_HASH', 1
FROM roles r
WHERE r.code = 'STAFF'
ON DUPLICATE KEY UPDATE
  role_id = VALUES(role_id),
  is_active = VALUES(is_active);

INSERT INTO records (sku, title, category, status, quantity, unit_price, created_by)
SELECT 'REC-001', 'Starter Item Alpha', 'GENERAL', 'ACTIVE', 25, 15.00, u.id
FROM users u
WHERE u.username = 'admin_user'
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  category = VALUES(category),
  status = VALUES(status),
  quantity = VALUES(quantity),
  unit_price = VALUES(unit_price);

INSERT INTO records (sku, title, category, status, quantity, unit_price, created_by)
SELECT 'REC-002', 'Low Stock Edge Case', 'INVENTORY', 'ACTIVE', 0, 42.50, u.id
FROM users u
WHERE u.username = 'staff_user'
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  category = VALUES(category),
  status = VALUES(status),
  quantity = VALUES(quantity),
  unit_price = VALUES(unit_price);

INSERT INTO records (sku, title, category, status, quantity, unit_price, created_by)
SELECT 'REC-003', 'Archived Legacy Record', 'ARCHIVE', 'INACTIVE', 10, 9.99, u.id
FROM users u
WHERE u.username = 'admin_user'
ON DUPLICATE KEY UPDATE
  title = VALUES(title),
  category = VALUES(category),
  status = VALUES(status),
  quantity = VALUES(quantity),
  unit_price = VALUES(unit_price);
