-- =============================================================================
-- V1__init_schema.sql
-- DSEMS – Tạo toàn bộ schema (11 bảng)
-- Khớp với Class Diagram v4.1 Final + SRS v4.0 mục 5.3
-- =============================================================================

-- ── 1. users ─────────────────────────────────────────────────────────────────
CREATE TABLE users (
    id                    BIGSERIAL PRIMARY KEY,
    username              VARCHAR(50)  NOT NULL,
    password_hash         VARCHAR(255) NOT NULL,
    email                 VARCHAR(150) NOT NULL,
    full_name             VARCHAR(150) NOT NULL,
    department            VARCHAR(100),
    enabled               BOOLEAN      NOT NULL DEFAULT TRUE,
    force_change_password BOOLEAN      NOT NULL DEFAULT FALSE,
    created_at            TIMESTAMP    NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_username UNIQUE (username),
    CONSTRAINT uq_users_email    UNIQUE (email)
);

-- ── 2. roles ─────────────────────────────────────────────────────────────────
CREATE TABLE roles (
    id        BIGSERIAL PRIMARY KEY,
    role_name VARCHAR(30) NOT NULL,

    CONSTRAINT uq_roles_name UNIQUE (role_name)
);

-- ── 3. user_roles (N-N) ──────────────────────────────────────────────────────
CREATE TABLE user_roles (
    user_id BIGINT NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    role_id BIGINT NOT NULL REFERENCES roles(id) ON DELETE CASCADE,

    PRIMARY KEY (user_id, role_id)
);

-- ── 4. categories ────────────────────────────────────────────────────────────
CREATE TABLE categories (
    id          BIGSERIAL PRIMARY KEY,
    name        VARCHAR(150) NOT NULL,
    description TEXT,
    parent_id   BIGINT       REFERENCES categories(id),
    is_deleted  BOOLEAN      NOT NULL DEFAULT FALSE,
    deleted_at  TIMESTAMP,
    deleted_by  BIGINT       REFERENCES users(id),

    -- Tên phải duy nhất trong cùng cha (null parent = root)
    CONSTRAINT uq_categories_name_parent UNIQUE (parent_id, name)
);

-- ── 5. documents ─────────────────────────────────────────────────────────────
CREATE TABLE documents (
    id                  BIGSERIAL    PRIMARY KEY,
    code                VARCHAR(50)  NOT NULL,
    title               VARCHAR(500) NOT NULL,
    document_type       VARCHAR(10)  NOT NULL DEFAULT 'VANBAN',  -- VANBAN | SR
    issued_date         DATE,
    effective_date      DATE,
    expiration_date     DATE         NOT NULL,
    status              VARCHAR(15)  NOT NULL DEFAULT 'ACTIVE',  -- UPCOMING|ACTIVE|EXPIRING|EXPIRED
    issuing_org         VARCHAR(200),
    notes               TEXT,
    is_deleted          BOOLEAN      NOT NULL DEFAULT FALSE,
    deleted_at          TIMESTAMP,
    deleted_by          BIGINT       REFERENCES users(id),
    category_id         BIGINT       NOT NULL REFERENCES categories(id),
    responsible_user_id BIGINT       REFERENCES users(id),
    created_by          BIGINT       NOT NULL REFERENCES users(id),
    created_at          TIMESTAMP    NOT NULL DEFAULT NOW(),
    updated_by          BIGINT       REFERENCES users(id),
    updated_at          TIMESTAMP    NOT NULL DEFAULT NOW(),

    -- BR-02: ngày hết hạn phải sau ngày hiệu lực
    CONSTRAINT chk_dates CHECK (
        effective_date IS NULL OR expiration_date > effective_date
    ),

    CONSTRAINT chk_document_type CHECK (document_type IN ('VANBAN', 'SR')),
    CONSTRAINT chk_status CHECK (status IN ('UPCOMING', 'ACTIVE', 'EXPIRING', 'EXPIRED'))
);

-- ── 6. document_files ────────────────────────────────────────────────────────
CREATE TABLE document_files (
    id            BIGSERIAL    PRIMARY KEY,
    document_id   BIGINT       NOT NULL REFERENCES documents(id) ON DELETE CASCADE,
    file_name     VARCHAR(255) NOT NULL,   -- tên gốc người dùng upload
    stored_name   VARCHAR(255) NOT NULL,   -- UUID.ext lưu trên disk
    file_path     VARCHAR(500) NOT NULL,
    file_size     BIGINT       NOT NULL,
    mime_type     VARCHAR(100) NOT NULL,
    uploaded_by   BIGINT       NOT NULL REFERENCES users(id),
    uploaded_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── 7. evaluation_reports ────────────────────────────────────────────────────
CREATE TABLE evaluation_reports (
    id               BIGSERIAL   PRIMARY KEY,
    document_id      BIGINT      NOT NULL REFERENCES documents(id),
    evaluation_date  DATE        NOT NULL,
    content          TEXT,
    conclusion       VARCHAR(20) NOT NULL,   -- PASS | FAIL | NEEDS_RENEWAL
    evaluator_id     BIGINT      NOT NULL REFERENCES users(id),
    is_deleted       BOOLEAN     NOT NULL DEFAULT FALSE,
    deleted_at       TIMESTAMP,
    deleted_by       BIGINT      REFERENCES users(id),
    created_by       BIGINT      NOT NULL REFERENCES users(id),
    created_at       TIMESTAMP   NOT NULL DEFAULT NOW(),
    updated_by       BIGINT      REFERENCES users(id),
    updated_at       TIMESTAMP   NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_conclusion CHECK (conclusion IN ('PASS', 'FAIL', 'NEEDS_RENEWAL'))
);

-- ── 8. evaluation_files ──────────────────────────────────────────────────────
CREATE TABLE evaluation_files (
    id            BIGSERIAL    PRIMARY KEY,
    report_id     BIGINT       NOT NULL REFERENCES evaluation_reports(id) ON DELETE CASCADE,
    file_name     VARCHAR(255) NOT NULL,
    stored_name   VARCHAR(255) NOT NULL,
    file_path     VARCHAR(500) NOT NULL,
    file_size     BIGINT       NOT NULL,
    mime_type     VARCHAR(100) NOT NULL,
    uploaded_by   BIGINT       NOT NULL REFERENCES users(id),
    uploaded_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- ── 9. alert_configs ─────────────────────────────────────────────────────────
CREATE TABLE alert_configs (
    id             BIGSERIAL   PRIMARY KEY,
    config_type    VARCHAR(10) NOT NULL,   -- GLOBAL | CATEGORY | DOCUMENT
    category_id    BIGINT      REFERENCES categories(id),
    document_id    BIGINT      REFERENCES documents(id),
    alert_days     INTEGER     NOT NULL DEFAULT 30,
    email_notify   BOOLEAN     NOT NULL DEFAULT FALSE,
    in_app_notify  BOOLEAN     NOT NULL DEFAULT TRUE,

    CONSTRAINT chk_config_type CHECK (config_type IN ('GLOBAL', 'CATEGORY', 'DOCUMENT')),

    -- Chỉ được có 1 config GLOBAL
    CONSTRAINT uq_global_config UNIQUE (config_type)
        DEFERRABLE INITIALLY DEFERRED,

    -- Category config: 1 config / danh mục
    CONSTRAINT uq_category_config UNIQUE (category_id),

    -- Document config: 1 config / văn bản
    CONSTRAINT uq_document_config UNIQUE (document_id)
);

-- ── 10. notifications ────────────────────────────────────────────────────────
CREATE TABLE notifications (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT       NOT NULL REFERENCES users(id),
    document_id  BIGINT       NOT NULL REFERENCES documents(id),
    type         VARCHAR(15)  NOT NULL,   -- EXPIRING | EXPIRED | SYSTEM
    alert_day    INTEGER,                 -- Mốc gửi: 30 / 15 / 7 / 1 (NULL = EXPIRED/SYSTEM)
    message      VARCHAR(500) NOT NULL,
    is_read      BOOLEAN      NOT NULL DEFAULT FALSE,
    sent_at      TIMESTAMP    NOT NULL DEFAULT NOW(),
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW(),
    read_at      TIMESTAMP,

    CONSTRAINT chk_noti_type CHECK (type IN ('EXPIRING', 'EXPIRED', 'SYSTEM')),

    -- Chống gửi trùng: mỗi mốc chỉ gửi 1 lần / user / document
    CONSTRAINT uq_notification_milestone UNIQUE (document_id, user_id, alert_day)
);

-- ── 11. audit_logs ───────────────────────────────────────────────────────────
CREATE TABLE audit_logs (
    id           BIGSERIAL    PRIMARY KEY,
    user_id      BIGINT       REFERENCES users(id),  -- NULL nếu action hệ thống
    action       VARCHAR(50)  NOT NULL,
    entity_type  VARCHAR(50),
    entity_id    BIGINT,
    old_value    JSONB,
    new_value    JSONB,
    ip_address   VARCHAR(45),   -- IPv4 hoặc IPv6
    user_agent   TEXT,
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);

-- =============================================================================
-- INDEXES
-- Đặt tên rõ ràng để dễ identify trong EXPLAIN ANALYZE
-- =============================================================================

-- documents
CREATE UNIQUE INDEX uq_documents_code ON documents (LOWER(code));
CREATE INDEX idx_documents_expiration_date ON documents(expiration_date) WHERE is_deleted = FALSE;
CREATE INDEX idx_documents_status          ON documents(status)          WHERE is_deleted = FALSE;
CREATE INDEX idx_documents_category_id     ON documents(category_id)     WHERE is_deleted = FALSE;
CREATE INDEX idx_documents_responsible     ON documents(responsible_user_id);
CREATE INDEX idx_documents_created_at      ON documents(created_at DESC);

-- notifications
CREATE INDEX idx_notifications_user_unread ON notifications(user_id, is_read) WHERE is_read = FALSE;
CREATE INDEX idx_notifications_document    ON notifications(document_id);
CREATE INDEX idx_notifications_sent_at     ON notifications(sent_at DESC);

-- audit_logs
CREATE INDEX idx_audit_logs_created_at  ON audit_logs(created_at DESC);
CREATE INDEX idx_audit_logs_user_id     ON audit_logs(user_id);
CREATE INDEX idx_audit_logs_entity      ON audit_logs(entity_type, entity_id);
CREATE INDEX idx_audit_logs_action      ON audit_logs(action);

-- categories
CREATE INDEX idx_categories_parent_id ON categories(parent_id) WHERE is_deleted = FALSE;

-- evaluation_reports
CREATE INDEX idx_eval_document_id ON evaluation_reports(document_id) WHERE is_deleted = FALSE;
CREATE INDEX idx_eval_evaluator_id ON evaluation_reports(evaluator_id);
