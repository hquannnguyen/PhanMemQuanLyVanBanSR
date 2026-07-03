-- 1. Thêm các cột mới vào bảng audit_logs
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS username VARCHAR(100);
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS description VARCHAR(255);
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS error_message TEXT;
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS status VARCHAR(20);
ALTER TABLE audit_logs ADD COLUMN IF NOT EXISTS module VARCHAR(50);

-- 2. Migrate dữ liệu cũ
-- Cập nhật cột username từ bảng users hoặc mặc định là 'SYSTEM'
UPDATE audit_logs al
SET username = COALESCE((SELECT u.username FROM users u WHERE u.id = al.user_id), 'SYSTEM');

-- Cập nhật cột status mặc định là 'SUCCESS'
UPDATE audit_logs SET status = 'SUCCESS';

-- Cập nhật cột module từ cột entity_type cũ
UPDATE audit_logs 
SET module = CASE 
        WHEN entity_type = 'DOCUMENT' THEN 'DOCUMENT'
        WHEN entity_type = 'USER' THEN 'USER'
        WHEN entity_type = 'CATEGORY' THEN 'CATEGORY'
        WHEN entity_type = 'EVALUATION' THEN 'EVALUATION'
        ELSE 'SYSTEM'
    END;

-- 3. Cập nhật các bản ghi cũ của cột action sang dạng Enum Action (LOGIN, LOGOUT, CREATE, UPDATE, DELETE, EXPORT, IMPORT, DOWNLOAD, UPLOAD)
UPDATE audit_logs 
SET action = CASE 
    WHEN action LIKE '%LOGIN%' THEN 'LOGIN'
    WHEN action LIKE '%LOGOUT%' THEN 'LOGOUT'
    WHEN action LIKE '%CREATE%' THEN 'CREATE'
    WHEN action LIKE '%UPDATE%' THEN 'UPDATE'
    WHEN action LIKE '%DELETE%' THEN 'DELETE'
    WHEN action LIKE '%EXPORT%' THEN 'EXPORT'
    WHEN action LIKE '%IMPORT%' THEN 'IMPORT'
    WHEN action LIKE '%DOWNLOAD%' THEN 'DOWNLOAD'
    WHEN action LIKE '%UPLOAD%' THEN 'UPLOAD'
    ELSE 'UPDATE'
END;

-- 4. Thiết lập ràng buộc NOT NULL cho các cột bắt buộc
ALTER TABLE audit_logs ALTER COLUMN username SET NOT NULL;
ALTER TABLE audit_logs ALTER COLUMN status SET NOT NULL;
ALTER TABLE audit_logs ALTER COLUMN module SET NOT NULL;
ALTER TABLE audit_logs ALTER COLUMN action SET NOT NULL;

-- 5. Loại bỏ các cột không dùng nữa
ALTER TABLE audit_logs DROP COLUMN IF EXISTS entity_type;

-- 6. Tạo các chỉ mục (indexes) phục vụ việc tìm kiếm nhanh
CREATE INDEX IF NOT EXISTS idx_audit_logs_username ON audit_logs(username);
CREATE INDEX IF NOT EXISTS idx_audit_logs_module ON audit_logs(module);
CREATE INDEX IF NOT EXISTS idx_audit_logs_action ON audit_logs(action);
CREATE INDEX IF NOT EXISTS idx_audit_logs_status ON audit_logs(status);
CREATE INDEX IF NOT EXISTS idx_audit_logs_module_created_at ON audit_logs(module, created_at DESC);
