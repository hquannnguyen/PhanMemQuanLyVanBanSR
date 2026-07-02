-- =============================================================================
-- V11__add_signer_and_effective_type.sql
-- Bổ sung cột lưu Người ký và Hình thức hiệu lực cho tài liệu
-- =============================================================================

ALTER TABLE documents ADD COLUMN sign_user VARCHAR(255);
ALTER TABLE documents ADD COLUMN effective_type VARCHAR(100);
