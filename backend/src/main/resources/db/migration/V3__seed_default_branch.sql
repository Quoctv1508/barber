-- Chi nhánh mặc định: barbers.branch_id bắt buộc, MVP chỉ có 1 chi nhánh (SPEC.md mục 3).
-- Giờ mở cửa mặc định 08:00-21:00 (SPEC.md mục 5). Tên/địa chỉ cập nhật sau khi có thông tin thật.
INSERT INTO branches (name, address, open_time, close_time) VALUES
  ('Chi nhánh chính', 'Chưa cập nhật', '08:00:00', '21:00:00');
