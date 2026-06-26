-- =============================================================================
-- V3__seed_admin.sql
-- Tạo tài khoản admin mặc định + cấu hình cảnh báo toàn cục
--
-- Mật khẩu mặc định: Admin@123456
-- BCrypt hash (cost 12) của "Admin@123456"
-- ⚠ PHẢI ĐỔI MẬT KHẨU SAU LẦN ĐĂNG NHẬP ĐẦU TIÊN
-- =============================================================================

-- Tài khoản admin mặc định
INSERT INTO users (username, password_hash, email, full_name, department, force_change_password)
VALUES (
    'admin',
    '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQyCkJ3fYgQIFOrmDHE2bKMR6',
    'admin@dsems.local',
    'Quản trị viên hệ thống',
    'IT',
    TRUE   -- Bắt buộc đổi mật khẩu khi đăng nhập lần đầu
);

-- Gán vai trò ADMIN
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u, roles r
WHERE u.username = 'admin'
  AND r.role_name = 'ROLE_ADMIN';

-- Cấu hình cảnh báo mặc định toàn cục
-- alert_days = 30: văn bản trong 30 ngày tới chuyển sang EXPIRING
-- email_notify = FALSE (mặc định tắt, admin tự bật sau)
-- in_app_notify = TRUE
INSERT INTO alert_configs (config_type, alert_days, email_notify, in_app_notify)
VALUES ('GLOBAL', 30, FALSE, TRUE);
