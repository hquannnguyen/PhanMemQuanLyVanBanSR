-- V5__seed_staff.sql
-- Tài khoản staff để test phân quyền (Mật khẩu: Staff@123456)
INSERT INTO users (username, password_hash, email, full_name, department, force_change_password)
VALUES (
    'staff',
    '$2a$12$sSotsRztbEyJjQd6WFhau./7n78llYDZTBK66GoZ0fdDmj4wtRrRS',
    'staff@dsems.local',
    'Nhân viên kiểm thử',
    'QA',
    FALSE
);

-- Gán vai trò ROLE_USER cho staff
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u, roles r
WHERE u.username = 'staff'
  AND r.role_name = 'ROLE_USER';
