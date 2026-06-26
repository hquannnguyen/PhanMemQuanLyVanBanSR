-- V6__update_admin_hash.sql
-- Cập nhật mật khẩu admin về đúng BCrypt hash của Admin@123456
UPDATE users
SET password_hash = '$2a$12$5qqzLi/BFKSef8fecA4FIeGIfHyyWKgf3JTPmZ2CuttRqPer30KFK'
WHERE username = 'admin';
