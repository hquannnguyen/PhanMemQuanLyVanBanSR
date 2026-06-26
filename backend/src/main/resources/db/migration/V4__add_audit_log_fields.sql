-- V4__add_audit_log_fields.sql
-- Thêm trường request_method và request_uri vào bảng audit_logs
ALTER TABLE audit_logs ADD COLUMN request_method VARCHAR(10);
ALTER TABLE audit_logs ADD COLUMN request_uri VARCHAR(255);
