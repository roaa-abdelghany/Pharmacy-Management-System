PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS roles (
                                     role_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                     role_name TEXT NOT NULL UNIQUE,
                                     description TEXT
);
CREATE TABLE IF NOT EXISTS permissions (
                                           permission_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                           permission_name TEXT NOT NULL UNIQUE,
                                           description TEXT
);
CREATE TABLE IF NOT EXISTS role_permissions (
                                                role_id INTEGER NOT NULL,
                                                permission_id INTEGER NOT NULL,
                                                PRIMARY KEY (role_id, permission_id),
    FOREIGN KEY (role_id) REFERENCES roles(role_id) ON DELETE CASCADE,
    FOREIGN KEY (permission_id) REFERENCES permissions(permission_id) ON DELETE CASCADE
    );
CREATE TABLE IF NOT EXISTS users (
                                     user_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                     name TEXT NOT NULL,
                                     username TEXT NOT NULL UNIQUE,
                                     email TEXT NOT NULL UNIQUE,
                                     password_hash TEXT NOT NULL,
                                     role_id INTEGER NOT NULL,
                                     is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (role_id) REFERENCES roles(role_id)
    );
CREATE TABLE IF NOT EXISTS categories (
                                          category_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                          category_name TEXT NOT NULL UNIQUE,
                                          description TEXT
);
CREATE TABLE IF NOT EXISTS medicines (
                                         medicine_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                         name TEXT NOT NULL,
                                         barcode TEXT NOT NULL UNIQUE,
                                         description TEXT,
                                         price NUMERIC NOT NULL CHECK (price >= 0),
    quantity INTEGER NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    expiry_date TEXT NOT NULL,
    minimum_stock_level INTEGER NOT NULL DEFAULT 0 CHECK (minimum_stock_level >= 0),
    category_id INTEGER NOT NULL,
    is_active INTEGER NOT NULL DEFAULT 1 CHECK (is_active IN (0,1)),
    FOREIGN KEY (category_id) REFERENCES categories(category_id)
    );
CREATE INDEX IF NOT EXISTS idx_medicines_name ON medicines(name);
CREATE INDEX IF NOT EXISTS idx_medicines_expiry ON medicines(expiry_date);
CREATE TABLE IF NOT EXISTS sales (
                                     sale_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                     sale_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                     total_amount NUMERIC NOT NULL CHECK (total_amount >= 0),
    status TEXT NOT NULL CHECK (status IN ('DRAFT','PENDING_PAYMENT','COMPLETED','CANCELLED')),
    user_id INTEGER NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    );
CREATE TABLE IF NOT EXISTS sale_items (
                                          sale_item_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                          sale_id INTEGER NOT NULL,
                                          medicine_id INTEGER NOT NULL,
                                          quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_price NUMERIC NOT NULL CHECK (unit_price >= 0),
    subtotal NUMERIC NOT NULL CHECK (subtotal >= 0),
    FOREIGN KEY (sale_id) REFERENCES sales(sale_id) ON DELETE CASCADE,
    FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id)
    );
CREATE TABLE IF NOT EXISTS payments (
                                        payment_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                        sale_id INTEGER NOT NULL,
                                        amount NUMERIC NOT NULL CHECK (amount >= 0),
    payment_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    payment_method TEXT NOT NULL CHECK (payment_method IN ('CASH','CARD','ONLINE')),
    payment_status TEXT NOT NULL CHECK (payment_status IN ('PENDING','SUCCESSFUL','FAILED')),
    transaction_reference TEXT,
    FOREIGN KEY (sale_id) REFERENCES sales(sale_id) ON DELETE CASCADE
    );
CREATE TABLE IF NOT EXISTS receipts (
                                        receipt_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                        sale_id INTEGER NOT NULL UNIQUE,
                                        receipt_number TEXT NOT NULL UNIQUE,
                                        issue_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                        total_amount NUMERIC NOT NULL CHECK (total_amount >= 0),
    FOREIGN KEY (sale_id) REFERENCES sales(sale_id)
    );
CREATE TABLE IF NOT EXISTS purchases (
                                         purchase_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                         purchase_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                         total_amount NUMERIC NOT NULL CHECK (total_amount >= 0),
    status TEXT NOT NULL CHECK (status IN ('PENDING','RECEIVED','CANCELLED')),
    received_date TEXT,
    user_id INTEGER NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    );
CREATE TABLE IF NOT EXISTS purchase_items (
                                              purchase_item_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                              purchase_id INTEGER NOT NULL,
                                              medicine_id INTEGER NOT NULL,
                                              quantity INTEGER NOT NULL CHECK (quantity > 0),
    unit_cost NUMERIC NOT NULL CHECK (unit_cost >= 0),
    subtotal NUMERIC NOT NULL CHECK (subtotal >= 0),
    FOREIGN KEY (purchase_id) REFERENCES purchases(purchase_id) ON DELETE CASCADE,
    FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id)
    );
CREATE TABLE IF NOT EXISTS stock_adjustments (
                                                 adjustment_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                                 medicine_id INTEGER NOT NULL,
                                                 adjustment_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                                                 quantity_change INTEGER NOT NULL CHECK (quantity_change <> 0),
    reason TEXT NOT NULL,
    user_id INTEGER NOT NULL,
    FOREIGN KEY (medicine_id) REFERENCES medicines(medicine_id),
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    );
CREATE TABLE IF NOT EXISTS reports (
                                       report_id INTEGER PRIMARY KEY AUTOINCREMENT,
                                       report_type TEXT NOT NULL CHECK (report_type IN ('SALES','INVENTORY','PAYMENT')),
    generated_date TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
    start_date TEXT,
    end_date TEXT,
    user_id INTEGER NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(user_id)
    );

INSERT OR IGNORE INTO roles(role_id, role_name, description) VALUES
 (1, 'ADMIN', 'Pharmacy manager with administrative access'),
 (2, 'PHARMACIST', 'Medicine and inventory operations'),
 (3, 'CASHIER', 'Sales and payment operations');
INSERT OR IGNORE INTO permissions(permission_name, description) VALUES
 ('MANAGE_USERS','Create, update, deactivate users and assign roles'),
 ('MANAGE_MEDICINES','Add, update and deactivate medicine records'),
 ('MANAGE_INVENTORY','View and adjust stock'),
 ('MANAGE_PURCHASES','Record and receive purchases'),
 ('PROCESS_SALES','Create and complete sales'),
 ('PROCESS_PAYMENTS','Record customer payments'),
 ('VIEW_REPORTS','View dashboard and reports');
INSERT OR IGNORE INTO role_permissions(role_id, permission_id)
SELECT r.role_id, p.permission_id FROM roles r CROSS JOIN permissions p WHERE r.role_name='ADMIN';
INSERT OR IGNORE INTO role_permissions(role_id, permission_id)
SELECT r.role_id, p.permission_id FROM roles r JOIN permissions p
WHERE r.role_name='PHARMACIST' AND p.permission_name IN ('MANAGE_MEDICINES','MANAGE_INVENTORY','MANAGE_PURCHASES','VIEW_REPORTS');
INSERT OR IGNORE INTO role_permissions(role_id, permission_id)
SELECT r.role_id, p.permission_id FROM roles r JOIN permissions p
WHERE r.role_name='CASHIER' AND p.permission_name IN ('PROCESS_SALES','PROCESS_PAYMENTS');
