INSERT INTO service_categories (name, sort_order) VALUES
  ('Cắt tóc', 1), ('Hoá chất', 2), ('Chăm sóc', 3);

INSERT INTO services (category_id, name, price, duration_minutes) VALUES
  (1, 'Cắt tóc nam', 100000, 30),
  (1, 'Cắt + gội', 150000, 45),
  (1, 'Cạo mặt', 50000, 15),
  (2, 'Nhuộm', 400000, 90),
  (2, 'Uốn', 500000, 120),
  (3, 'Gội massage', 80000, 30),
  (3, 'Đắp mặt nạ', 120000, 30);
