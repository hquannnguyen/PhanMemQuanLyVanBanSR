-- =============================================================================
-- V10__hierarchical_node_structure.sql
-- Nâng cấp cấu trúc lưu trữ phẳng sang cấu trúc cây thư mục đệ quy (Node Structure)
-- =============================================================================

-- 1. Tạo bảng nodes
CREATE TABLE nodes (
    id            BIGSERIAL PRIMARY KEY,
    parent_id     BIGINT REFERENCES nodes(id) ON DELETE CASCADE,
    name          VARCHAR(255) NOT NULL,
    type          VARCHAR(20) NOT NULL, -- 'FOLDER' | 'DOCUMENT'
    created_at    TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by_id BIGINT REFERENCES users(id),
    
    CONSTRAINT chk_node_type CHECK (type IN ('FOLDER', 'DOCUMENT'))
);

-- 2. Thêm cột tạm node_id vào các bảng hiện tại để thực hiện migration
ALTER TABLE categories ADD COLUMN node_id BIGINT REFERENCES nodes(id);
ALTER TABLE documents ADD COLUMN node_id BIGINT REFERENCES nodes(id);

-- 3. Di chuyển danh mục (categories) sang nodes kiểu 'FOLDER'
-- Bước 3.1: Di chuyển các danh mục cha (root) và cập nhật node_id
DO $$
DECLARE
    cat_rec RECORD;
    new_node_id BIGINT;
BEGIN
    FOR cat_rec IN SELECT id, name FROM categories WHERE parent_id IS NULL LOOP
        INSERT INTO nodes (name, type, created_at, created_by_id)
        VALUES (cat_rec.name, 'FOLDER', NOW(), NULL)
        RETURNING id INTO new_node_id;
        
        UPDATE categories SET node_id = new_node_id WHERE id = cat_rec.id;
    END LOOP;
END $$;

-- Bước 3.2: Di chuyển các danh mục con và cập nhật node_id đệ quy
DO $$
DECLARE
    inserted_count INT;
    new_node_id BIGINT;
    cat_rec RECORD;
BEGIN
    LOOP
        inserted_count := 0;
        FOR cat_rec IN 
            SELECT c.id, c.name, cp.node_id AS parent_node_id
            FROM categories c
            JOIN categories cp ON c.parent_id = cp.id
            WHERE c.node_id IS NULL AND cp.node_id IS NOT NULL
        LOOP
            INSERT INTO nodes (parent_id, name, type, created_at, created_by_id)
            VALUES (cat_rec.parent_node_id, cat_rec.name, 'FOLDER', NOW(), NULL)
            RETURNING id INTO new_node_id;
            
            UPDATE categories SET node_id = new_node_id WHERE id = cat_rec.id;
            inserted_count := inserted_count + 1;
        END LOOP;
        
        IF inserted_count = 0 THEN
            EXIT;
        END IF;
    END LOOP;
END $$;

-- 4. Di chuyển tài liệu (documents) sang nodes kiểu 'DOCUMENT'
DO $$
DECLARE
    doc_rec RECORD;
    new_node_id BIGINT;
BEGIN
    FOR doc_rec IN 
        SELECT d.id, d.title, d.created_at, d.created_by, c.node_id as parent_node_id 
        FROM documents d
        LEFT JOIN categories c ON d.category_id = c.id
    LOOP
        INSERT INTO nodes (parent_id, name, type, created_at, created_by_id)
        VALUES (doc_rec.parent_node_id, doc_rec.title, 'DOCUMENT', doc_rec.created_at, doc_rec.created_by)
        RETURNING id INTO new_node_id;
        
        UPDATE documents SET node_id = new_node_id WHERE id = doc_rec.id;
    END LOOP;
END $$;

-- 5. Cập nhật khóa ngoại của các bảng liên quan sang node_id mới của documents
-- Drop các foreign key constraints trỏ tới documents.id
ALTER TABLE document_files DROP CONSTRAINT IF EXISTS document_files_document_id_fkey;
ALTER TABLE evaluation_reports DROP CONSTRAINT IF EXISTS evaluation_reports_document_id_fkey;
ALTER TABLE alert_configs DROP CONSTRAINT IF EXISTS alert_configs_document_id_fkey;
ALTER TABLE notifications DROP CONSTRAINT IF EXISTS notifications_document_id_fkey;

-- Cập nhật giá trị foreign key sang node_id
UPDATE document_files df SET document_id = d.node_id FROM documents d WHERE df.document_id = d.id;
UPDATE evaluation_reports er SET document_id = d.node_id FROM documents d WHERE er.document_id = d.id;
UPDATE alert_configs ac SET document_id = d.node_id FROM documents d WHERE ac.document_id = d.id;
UPDATE notifications n SET document_id = d.node_id FROM documents d WHERE n.document_id = d.id;

-- 6. Tái cấu trúc bảng documents: thay thế id bằng node_id làm khóa chính
ALTER TABLE documents DROP CONSTRAINT IF EXISTS documents_pkey CASCADE;
ALTER TABLE documents DROP COLUMN IF EXISTS id;
ALTER TABLE documents RENAME COLUMN node_id TO id;
ALTER TABLE documents ADD PRIMARY KEY (id);

-- Re-create các foreign key constraints trỏ tới documents(id) mới
ALTER TABLE document_files ADD CONSTRAINT document_files_document_id_fkey FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE;
ALTER TABLE evaluation_reports ADD CONSTRAINT evaluation_reports_document_id_fkey FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE;
ALTER TABLE alert_configs ADD CONSTRAINT alert_configs_document_id_fkey FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE;
ALTER TABLE notifications ADD CONSTRAINT notifications_document_id_fkey FOREIGN KEY (document_id) REFERENCES documents(id) ON DELETE CASCADE;

-- 7. Thay đổi cấu hình cảnh báo của danh mục sang cấu hình của Node
ALTER TABLE alert_configs DROP CONSTRAINT IF EXISTS alert_configs_category_id_fkey;
ALTER TABLE alert_configs DROP CONSTRAINT IF EXISTS uq_category_config;

-- Cập nhật alert_configs.category_id sang node_id tương ứng
ALTER TABLE alert_configs ADD COLUMN node_id BIGINT REFERENCES nodes(id) ON DELETE CASCADE;
UPDATE alert_configs ac SET node_id = c.node_id FROM categories c WHERE ac.category_id = c.id;
ALTER TABLE alert_configs DROP COLUMN IF EXISTS category_id;
ALTER TABLE alert_configs ADD CONSTRAINT uq_node_config UNIQUE (node_id);

-- 8. Dọn dẹp và xóa các bảng/cột cũ
ALTER TABLE documents DROP COLUMN IF EXISTS category_id;
DROP TABLE IF EXISTS categories CASCADE;
