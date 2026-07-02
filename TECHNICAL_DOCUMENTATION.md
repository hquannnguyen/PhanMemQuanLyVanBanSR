# TÀI LIỆU KỸ THUẬT & KIẾN TRÚC HỆ THỐNG DSEMS
## Hệ thống Quản lý và Cảnh báo Hết hạn Văn bản & Yêu cầu Dịch vụ (SR)

Tài liệu này trình bày chi tiết về kiến trúc hệ thống, thiết kế cơ sở dữ liệu, quy trình nghiệp vụ cốt lõi và các giải pháp kỹ thuật được triển khai trong ứng dụng **DSEMS**.

---

## 1. Kiến trúc Hệ thống Tổng thể

DSEMS tuân thủ kiến trúc **3 lớp (3-Tier Architecture)** phân rã dưới dạng các Container Docker hoạt động độc lập và liên thông:

```mermaid
graph TD
    Client[Vue 3 SPA - Frontend] -->|HTTP / REST API| Nginx[Nginx Reverse Proxy]
    Nginx -->|Proxy Pass /api/*| Backend[Spring Boot - Backend]
    Backend -->|JPA / PostgreSQL Driver| DB[(PostgreSQL 15)]
    Backend -->|Giao thức S3| MinIO[(MinIO Object Storage)]
    Backend -->|Giao thức SMTP| Mailpit[Mailpit SMTP Server]
```

### 1.1 Thành phần & Công nghệ sử dụng
*   **Frontend (Tầng hiển thị)**: Ứng dụng Single Page Application (SPA) xây dựng bằng **Vue 3**, **TypeScript** và thư viện giao diện **Element Plus**. Sử dụng **Pinia** để quản lý trạng thái tập trung và **Vite** để đóng gói mã nguồn.
*   **Reverse Proxy / Web Server**: **Nginx** tiếp nhận yêu cầu ở cổng `83` (trong môi trường phát triển) hoặc `80` (trong production), phân phối các tệp tĩnh của Frontend và chuyển tiếp (proxy pass) các API bắt đầu bằng `/api` tới Backend.
*   **Backend (Tầng nghiệp vụ)**: **Spring Boot 3.x** trên nền tảng Java 17, cung cấp các RESTful API bảo mật.
*   **Cơ sở dữ liệu (Tầng lưu trữ dữ liệu có cấu trúc)**: **PostgreSQL 15** lưu trữ toàn bộ thông tin quan hệ của hệ thống.
*   **Lưu trữ đối tượng (Object Storage)**: **MinIO** (tương thích chuẩn S3) lưu trữ tệp tin đính kèm và văn bản tải lên.
*   **Mail server giả lập**: **Mailpit** đóng vai trò là một SMTP server ảo để bắt và kiểm thử các email cảnh báo tự động gửi đi.

---

## 2. Thiết kế Cơ sở dữ liệu (Schema Design)

Cơ sở dữ liệu của DSEMS được chuẩn hóa tốt và quản lý phiên bản tự động bằng Flyway migrations.

### 2.1 Sơ đồ Quan hệ Thực thể (ERD)

```mermaid
erDiagram
    USERS ||--o{ USER_ROLES : has
    ROLES ||--o{ USER_ROLES : links
    NODES ||--|| CATEGORIES : extends
    NODES ||--|| DOCUMENTS : extends
    NODES ||--o{ NODES : self-references
    DOCUMENTS ||--o{ ALERT_CONFIGS : configures
    CATEGORIES ||--o{ ALERT_CONFIGS : configures
    ALERT_CONFIGS ||--|{ ALERT_MILESTONES : defines
    DOCUMENTS ||--o{ NOTIFICATIONS : triggers
    DOCUMENTS ||--o{ EVALUATION_REPORTS : evaluates
    USERS ||--o{ AUDIT_LOGS : performs
```

### 2.2 Chi tiết các Bảng chính

1.  **`users`**: Lưu tài khoản, mật khẩu băm BCrypt, email và trạng thái buộc đổi mật khẩu lần đầu (`force_change_password`).
2.  **`roles`**: Lưu các vai trò hệ thống (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_USER`).
3.  **`nodes`**: Bảng cốt lõi của **Cây thư mục phân cấp**, tự tham chiếu bằng cột `parent_id` và phân loại bằng `node_type` (`FOLDER`/`DOCUMENT`).
4.  **`categories`**: Kế thừa từ `nodes` thông qua khóa chính chia sẻ `@MapsId` để lưu thông tin thư mục/danh mục.
5.  **`documents`**: Kế thừa từ `nodes` thông qua khóa chính chia sẻ `@MapsId` để lưu trữ siêu dữ liệu văn bản (mã, ngày hiệu lực/ngày hết hạn, người phụ trách, trạng thái).
6.  **`alert_configs`**: Lưu cấu hình nhận thông báo (email/in-app) theo 3 cấp độ: Toàn cục (Global), Danh mục (Category) và Văn bản (Document).
7.  **`alert_milestones`**: Các mốc cảnh báo hết hạn cụ thể (ví dụ: trước 30 ngày, 15 ngày, 7 ngày, 1 ngày).
8.  **`notifications`**: Lưu vết các thông báo hệ thống và trạng thái đã đọc/chưa đọc.
9.  **`evaluation_reports`**: Lưu trữ các báo cáo đánh giá định kỳ và tệp đính kèm trước khi tiến hành gia hạn văn bản.
10. **`audit_logs`**: Nhật ký kiểm toán thao tác, lưu địa chỉ IP, User Agent, API Path và các bản ghi snapshot dạng JSONB trước và sau khi thay đổi.

---

## 3. Các Phân hệ & Giải thuật Cốt lõi

### 3.1 Cấu trúc Cây Danh mục Phân cấp (JPA Joined Inheritance)
Để quản lý thư mục và văn bản đồng nhất trên một cây thư mục động, hệ thống áp dụng mô hình **Joined Table Inheritance** trong JPA/Hibernate:

```java
@Entity
@Table(name = "nodes")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Node {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String name;
    
    @Enumerated(EnumType.STRING)
    private NodeType nodeType; // FOLDER, DOCUMENT
    
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_id")
    private Node parent;
}
```

*   **Đồng bộ hóa Xóa lan truyền (JPA Cascading)**: Khi xóa một thư mục cha, cấu hình `CascadeType.ALL` kết hợp `orphanRemoval = true` sẽ kích hoạt xóa đệ quy toàn bộ thư mục con và văn bản bên trong, tránh triệt để lỗi mồ côi khóa ngoại trong cơ sở dữ liệu.

---

### 3.2 Cơ chế tự động trích xuất Metadata (Auto-fill Parser Engine)
Khi người dùng tải văn bản lên, hệ thống sẽ đọc và tự động gợi ý các trường biểu mẫu thông qua luồng xử lý sau:

```mermaid
sequenceDiagram
    actor User as Người dùng
    participant Controller as DocumentController
    participant Tika as Apache Tika Service
    participant Engine as ExtractionService
    
    User->>Controller: Tải tệp lên (Multipart File)
    Controller->>Tika: Xác thực kiểu MIME thực tế
    Tika-->>Controller: Trả về kiểu MIME (e.g. application/pdf)
    Controller->>Engine: Đọc nội dung (PDFBox / Apache POI)
    Engine->>Engine: Trích xuất chuỗi văn bản thô
    Engine->>Engine: So khớp biểu thức chính quy (Regex)
    Engine-->>User: Trả về DTO gợi ý (Mã, Ngày hiệu lực/hết hạn, Người ký, Cơ quan ban hành)
```

*   **Xác thực tệp**: Thư viện Apache Tika phân tích nội dung nhị phân (magic bytes) để phát hiện định dạng tệp chuẩn, ngăn chặn người dùng tải lên mã độc đổi đuôi file.
*   **Bộ phân tích Regex**: Định dạng lại ngày tháng Việt Nam viết tay (ngày... tháng... năm...) sang chuỗi ISO `YYYY-MM-DD` để gán vào thuộc tính thực thể.

---

### 3.3 Tiến trình quét hạn Scheduler & Đồng bộ múi giờ
Tiến trình Spring Scheduler chạy hàng ngày vào lúc `00:01` sáng để kiểm tra hiệu lực của tất cả văn bản hoạt động.

```
+---------------------------------------------------------+
|                  Scheduler chạy lúc 00:01               |
+---------------------------+-----------------------------+
                            |
                            v
            Quét các văn bản ACTIVE (Đang hoạt động)
                            |
                            v
       Tính toán: AlertDays = Ngày hết hạn - Hôm nay
                            |
                            v
     So khớp AlertDays với các mốc Milestone trong AlertConfig
                            |
             +--------------+--------------+
             |                             |
          Khớp mốc                      Không khớp
             |                             |
             v                             v
     Tạo thông báo In-app               Bỏ qua văn bản
     Gửi Email qua Mailpit / SMTP
     Cập nhật Trạng thái văn bản
```

#### Đồng bộ hóa múi giờ chuẩn Việt Nam (GMT+7 Asia/Ho_Chi_Minh)
Để tránh các lỗi Scheduler chạy sai giờ hoặc lệch ngày do hạ tầng Docker mặc định múi giờ UTC:
1.  **JVM Timezone Force**: Khởi tạo ngay tại Entrypoint của Spring Boot:
    ```java
    @PostConstruct
    public void init() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
    }
    ```
2.  **Container Sync**: Đồng bộ múi giờ PostgreSQL và Backend thông qua biến cấu hình môi trường `TZ` trong tệp `docker-compose.yml`:
    ```yaml
    environment:
      TZ: Asia/Ho_Chi_Minh
    ```

---

### 3.4 Module Nhật ký Tác động & Kiểm toán (Audit Log Module)
Hệ thống sử dụng cơ chế AOP (Aspect-Oriented Programming) can thiệp tại tầng Service Implementation để ghi nhận toàn bộ hoạt động chỉnh sửa dữ liệu của người dùng.

#### Điểm nổi bật về kiến trúc:
*   **Tách biệt mã nguồn**: Tầng nghiệp vụ chỉ cần gắn chú thích `@Audit(action = AuditAction.UPDATE, module = AuditModule.DOCUMENT)` mà không cần tự viết mã lưu log.
*   **Ghi log Nguyên tử (Atomic Logging)**: Đảm bảo chỉ sinh ra duy nhất một bản ghi log cho mỗi giao thức nghiệp vụ. Nếu xảy ra lỗi hoặc ngoại lệ (exception), Aspect sẽ bắt lấy thông báo lỗi, lưu vào cột `error_message` và đánh dấu trạng thái thực hiện là `FAILED` mà không làm gián đoạn luồng ném lỗi của hệ thống.
*   **Xử lý không có Session HTTP**: Aspect sử dụng `RequestContextHolder` để bắt IP và User Agent. Nếu là tiến trình chạy ngầm (ví dụ: Scheduler), Aspect tự động nhận diện tài khoản tác nhân là `"SYSTEM"`.
*   **Tuần tự hóa Snapshot an toàn (Reflection-based)**:
    *   Trước khi thực hiện chỉnh sửa (`UPDATE`/`DELETE`), Aspect gọi `EntityManager` để truy vấn trạng thái gốc dưới DB và lưu làm `oldValue`.
    *    Aspect sử dụng Reflection để quét các thuộc tính kiểu dữ liệu cơ bản (String, số, boolean, ngày tháng) để tuần tự hóa thành chuỗi JSONB, loại bỏ hoàn toàn các liên kết JPA giúp tránh lỗi Lazy Loading Exception hoặc lỗi đệ quy vòng lặp vô hạn (Circular Dependency).
*   **Tối ưu hóa tìm kiếm nhanh bằng Chỉ mục**:
    ```sql
    CREATE INDEX idx_audit_created_at ON audit_logs(created_at DESC);
    CREATE INDEX idx_audit_search ON audit_logs(username, module, action, status);
    ```

---

## 4. Cơ chế Bảo mật hệ thống
*   **Xác thực**: Sử dụng cơ chế token không trạng thái **JWT (JSON Web Token)**.
*   **Phân quyền (RBAC)**: Phân quyền rõ rệt cho các API dựa trên các vai trò:
    *   `ROLE_ADMIN`: Xem và quản trị tài khoản, phân quyền, cấu hình hệ thống, xem nhật ký kiểm toán (Audit Logs).
    *   `ROLE_MANAGER`: Quản lý danh mục, thêm/sửa/xóa văn bản, phê duyệt báo cáo đánh giá.
    *   `ROLE_USER`: Xem dashboard, lọc danh sách văn bản và nhận thông báo.
*   **Luồng buộc đổi mật khẩu lần đầu (Force Password Change)**: Khi người dùng đăng nhập bằng tài khoản mặc định, API trả về JWT kèm cờ `forceChangePassword: true`. Vue Router Guard trên Frontend sẽ khóa và chuyển hướng người dùng trực tiếp tới trang đổi mật khẩu mới, không cho phép truy cập các chức năng khác cho đến khi việc đổi mật khẩu thành công.
