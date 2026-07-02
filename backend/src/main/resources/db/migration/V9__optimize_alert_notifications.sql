-- =============================================================================
-- V9__optimize_alert_notifications.sql
-- Tối ưu hóa hệ thống cảnh báo hết hạn và bảng thông báo
-- =============================================================================

-- 1. Cập nhật trạng thái vật lý của văn bản (Loại bỏ EXPIRING)
UPDATE documents SET status = 'ACTIVE' WHERE status = 'EXPIRING';

ALTER TABLE documents DROP CONSTRAINT IF EXISTS chk_status;
ALTER TABLE documents ADD CONSTRAINT chk_status CHECK (status IN ('UPCOMING', 'ACTIVE', 'EXPIRED'));

-- 2. Tạo bảng mới alert_milestones
CREATE TABLE alert_milestones (
    id              BIGSERIAL PRIMARY KEY,
    alert_config_id BIGINT NOT NULL REFERENCES alert_configs(id) ON DELETE CASCADE,
    value           INTEGER NOT NULL,
    unit            VARCHAR(10) NOT NULL, -- 'DAY' | 'HOUR'
    sort_order      INTEGER NOT NULL,
    enabled         BOOLEAN NOT NULL DEFAULT TRUE,
    
    CONSTRAINT chk_milestone_unit CHECK (unit IN ('DAY', 'HOUR')),
    CONSTRAINT uq_alert_milestone_value UNIQUE (alert_config_id, value, unit)
);

-- Seed các mốc mặc định (30D, 15D, 7D, 24H, 18H, 12H, 6H, 1H) vào GLOBAL config
INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 30, 'DAY', 1, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 15, 'DAY', 2, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 7, 'DAY', 3, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 24, 'HOUR', 4, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 18, 'HOUR', 5, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 12, 'HOUR', 6, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 6, 'HOUR', 7, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

INSERT INTO alert_milestones (alert_config_id, value, unit, sort_order, enabled)
SELECT id, 1, 'HOUR', 8, TRUE FROM alert_configs WHERE config_type = 'GLOBAL';

-- 3. Cấu trúc lại bảng notifications
ALTER TABLE notifications ADD COLUMN milestone VARCHAR(30);

-- Di chuyển dữ liệu cũ sang cấu trúc mới
UPDATE notifications SET milestone = 'M_' || alert_day || 'D' WHERE type = 'EXPIRING' AND alert_day IS NOT NULL;
UPDATE notifications SET milestone = 'EXPIRED' WHERE type = 'EXPIRED';
UPDATE notifications SET milestone = 'SYSTEM' WHERE type = 'SYSTEM';

-- Thêm cột status để quản lý trạng thái gửi/đọc thông báo
ALTER TABLE notifications ADD COLUMN status VARCHAR(15) NOT NULL DEFAULT 'PENDING';

-- Chuyển trạng thái đọc cũ
UPDATE notifications SET status = 'READ' WHERE is_read = TRUE;
UPDATE notifications SET status = 'SENT' WHERE is_read = FALSE;

-- Xóa cột và ràng buộc cũ
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS uq_notification_milestone;
ALTER TABLE notifications DROP COLUMN IF EXISTS alert_day;
ALTER TABLE notifications DROP COLUMN IF EXISTS is_read;

-- Dọn dẹp các thông báo trùng lặp trước khi tạo constraint
DELETE FROM notifications n1
USING notifications n2
WHERE n1.id < n2.id
  AND n1.document_id = n2.document_id
  AND n1.user_id = n2.user_id
  AND n1.milestone = n2.milestone
  AND n1.milestone IS NOT NULL;

-- Thêm ràng buộc duy nhất mới
ALTER TABLE notifications ADD CONSTRAINT uq_notification_milestone UNIQUE (document_id, user_id, milestone);

