-- Optional development data. Run only on a disposable/test database.
-- Create a user through the application's AuthService once implemented; passwords must be hashed.
INSERT OR IGNORE INTO categories(category_id, category_name, description) VALUES
 (1, 'Pain Relief', 'Medicines used for pain and fever'),
 (2, 'Vitamins', 'Vitamin and mineral supplements'),
 (3, 'First Aid', 'Basic first aid products');
INSERT OR IGNORE INTO medicines(medicine_id,name,barcode,description,price,quantity,expiry_date,minimum_stock_level,category_id,is_active) VALUES
 (1,'Paracetamol 500mg','DEMO-1001','Demo record only',25.00,100,'2027-12-31',20,1,1),
 (2,'Vitamin C 1000mg','DEMO-1002','Demo record only',80.00,35,'2027-10-31',10,2,1),
 (3,'Antiseptic Solution','DEMO-1003','Demo record only',45.00,8,'2027-06-30',10,3,1);
