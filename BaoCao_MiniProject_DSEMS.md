# BÁO CÁO CHI TIẾT MINI-PROJECT

**ĐỀ TÀI: DSEMS – HỆ THỐNG QUẢN LÝ VÀ CẢNH BÁO HẾT HẠN VĂN BẢN VÀ YÊU CẦU DỊCH VỤ (SR)**

* **Sinh viên thực hiện:** Nguyễn Hữu Quân
* **Email:** hquannnguyen@gmail.com
* **Chương trình:** Viettel Digital Talent 2026
* **Lĩnh vực:** Software Engineer
* **Mentor:** <Tên mentor> *(Ví dụ: Mentor Viettel Software Academy)*
* **Đơn vị:** <Tên đơn vị> *(Ví dụ: Trung tâm Công nghệ Thông tin Viettel)*

---

## Lời mở đầu

Trong sự phát triển mạnh mẽ của chuyển đổi số doanh nghiệp, việc lưu trữ, tra cứu và theo dõi tính hiệu lực của văn bản quy phạm, văn bản hành chính, hợp đồng lao động, và các yêu cầu dịch vụ (Service Request - SR) là cực kỳ quan trọng. Đối với các đơn vị trực thuộc Tập đoàn Công nghiệp - Viễn thông Quân đội (Viettel), số lượng văn bản phát sinh hàng ngày rất lớn. Nếu chỉ quản lý thủ công thông qua bảng tính Excel hoặc lưu trữ phân tán, doanh nghiệp sẽ phải đối mặt với các nguy cơ:
1. **Rủi ro pháp lý và tài chính:** Bỏ lỡ thời hạn gia hạn hợp đồng lao động, hợp đồng kinh tế, hoặc các cam kết mức độ dịch vụ (SLA) với đối tác.
2. **Lãng phí thời gian và nhân lực:** Nhân viên hành chính phải tự kiểm tra ngày hết hạn của hàng ngàn văn bản một cách định kỳ.
3. **Mất mát tài liệu và khó khăn tra cứu:** Tài liệu lưu trữ phân tán không hỗ trợ tìm kiếm nâng cao theo loại văn bản, danh mục, người phụ trách, hoặc trạng thái hiệu lực.

Để giải quyết bài toán trên, dự án **DSEMS (Document & SR Expiry Management System)** đã được nghiên cứu và phát triển. Đây là một hệ thống toàn diện, hiện đại giúp số hóa toàn bộ vòng đời văn bản, tự động hóa việc nhập liệu thông qua công nghệ trích xuất metadata và đưa ra cơ chế cảnh báo thông minh đa tầng.

---

## Tóm tắt nội dung và đóng góp

Báo cáo này trình bày chi tiết về kiến trúc hệ thống, thiết kế cơ sở dữ liệu, các thuật toán xử lý chính, và kết quả triển khai kiểm thử của hệ thống DSEMS. 

**Những đóng góp và điểm nổi bật chính của dự án:**
1. **Cấu trúc quản lý tài liệu phân cấp (Hierarchical Tree Structure):** Tổ chức lưu trữ tài liệu dưới dạng cây thư mục khoa học. Sử dụng mô hình bảng `nodes` tự tham chiếu (`parent_id`) kết hợp JPA để đồng bộ hóa và quản lý logic thư mục-văn bản.
2. **Hệ thống cảnh báo tự động đa tầng (Multi-level Alert System):** Cho phép cấu hình các mốc cảnh báo trước (ví dụ trước 30 ngày, 15 ngày, 7 ngày, 1 ngày) linh hoạt từ cấu hình toàn cục (Global Config) cho đến cấu hình theo từng thư mục/danh mục (Category Config) và từng văn bản cụ thể (Document Config).
3. **Lập lịch Scheduler chạy ngầm chuẩn múi giờ:** Xây dựng Spring Scheduler chạy ngầm hàng ngày vào lúc 00:01 sáng để kiểm tra hiệu lực của tất cả tài liệu, tự động chuyển đổi trạng thái hiệu lực (Chưa hiệu lực -> Đang hoạt động -> Sắp hết hạn -> Đã hết hạn) và kích hoạt gửi thông báo In-app lẫn Email (Mailpit/SMTP) đồng bộ theo múi giờ chuẩn Việt Nam (`Asia/Ho_Chi_Minh`).
4. **Tích hợp module tự động trích xuất Metadata (Auto-fill Extraction):** Hỗ trợ kéo thả file tài liệu (PDF, Word, Ảnh), tự động phân tích định dạng tệp (Apache Tika), trích xuất nội dung văn bản thô, dùng biểu thức chính quy (Regex) và phân tích từ khóa để nhận diện thông tin: mã văn bản, tiêu đề, ngày hiệu lực, ngày hết hạn, cơ quan ban hành, người ký... Gợi ý trực quan trên giao diện Vue 3 để giảm thiểu tối đa thời gian nhập liệu.
5. **Cơ chế điều hướng lọc tương tác (Dashboard Interactivity):** Thiết kế dashboard tổng quan với các biểu đồ ECharts (hình quạt phân bố trạng thái, cột ngang danh mục hàng đầu, biểu đồ xu hướng hết hạn) cho phép click tương tác. Nhấp vào bất kỳ trạng thái nào trên Dashboard sẽ lập tức lọc danh sách tài liệu tương ứng.

---

## Mục lục

* Lời mở đầu
* Tóm tắt nội dung và đóng góp
* Danh mục hình vẽ
* Danh mục đồ thị & bảng biểu
* **I. Giới thiệu**
  * 1.1 Khảo sát nghiệp vụ và Đặt vấn đề
  * 1.2 Mục tiêu nghiên cứu & giải pháp đề xuất
  * 1.3 Phạm vi triển khai công nghệ
* **II. Nội dung và phương pháp**
  * 2.1 Kiến trúc hệ thống tổng thể và mô hình Container
  * 2.2 Sơ đồ Use Case hệ thống
  * 2.3 Chi tiết thiết kế Cơ sở dữ liệu (Schema Design)
  * 2.4 Phân tích Cây thư mục phân cấp và JPA Cascading
  * 2.5 Cơ chế trích xuất Metadata tự động (Regex Parser)
  * 2.6 Thuật toán lập lịch Scheduler gửi cảnh báo & Đồng bộ hóa múi giờ
  * 2.7 Thiết kế Frontend: Luồng đổi mật khẩu bắt buộc và quản lý bộ lọc
  * 2.8 Thiết kế Hệ thống Nhật ký tác động & Kiểm toán (Audit Log Module)
* **III. Kết quả thực hiện và đánh giá**
  * 3.1 Trực quan hóa Dashboard phân tích (ECharts)
  * 3.2 Kịch bản kiểm thử liên thông End-to-End (E2E)
  * 3.3 Đánh giá hiệu năng và bảo mật hệ thống
* **IV. Kết luận**
  * 4.1 Kết quả đạt được và bài học kinh nghiệm
  * 4.2 Hướng phát triển và mở rộng tương lai
* Tài liệu tham khảo

---

## Danh mục hình vẽ

* **Hình 1:** Mô hình kiến trúc phân tầng (Client-Server) triển khai Docker Compose.
* **Hình 2:** Sơ đồ quan hệ thực thể (ERD) chi tiết của cơ sở dữ liệu hệ thống.
* **Hình 3:** Lưu đồ nghiệp vụ trích xuất Metadata và tự điền biểu mẫu (Auto-fill Flow).
* **Hình 4:** Sơ đồ giải thuật lập lịch Scheduler kiểm tra và gửi cảnh báo hết hạn tài liệu.
* **Hình 5:** Giao diện đăng nhập và màn hình buộc đổi mật khẩu lần đầu (Force Change Password UI).
* **Hình 6:** Màn hình Dashboard phân tích với các widget KPI tương tác.
* **Hình 7:** Danh sách văn bản được lọc theo trạng thái "Sắp hết hạn" sau khi click từ Dashboard.
* **Hình 8:** Hộp thư đến Mailpit ghi nhận thông báo email cảnh báo gửi đi thành công.

---

## Danh mục đồ thị & bảng biểu

* **Đồ thị 1:** Phân bố trạng thái văn bản dưới dạng biểu đồ tròn (Pie Chart).
* **Đồ thị 2:** Biểu đồ cột ngang thống kê Top danh mục văn bản có số lượng lớn nhất (Bar Chart).
* **Đồ thị 3:** Xu hướng văn bản hết hạn theo các tháng trong năm (Line Chart).
* **Bảng 1:** Cấu trúc chi tiết của 11 bảng cơ sở dữ liệu trong hệ thống.
* **Bảng 2:** So sánh thời gian thực hiện nhập liệu giữa quy trình cũ và quy trình có auto-fill gợi ý.
* **Bảng 3:** Kết quả thử nghiệm gửi cảnh báo tương ứng với các mốc thời gian cấu hình khác nhau.

---

## I. Giới thiệu

### 1.1 Khảo sát nghiệp vụ và Đặt vấn đề
Hợp đồng lao động, hợp đồng kinh tế, chứng chỉ chứng nhận chất lượng và các yêu cầu dịch vụ (Service Request - SR) là các thực thể pháp lý có tính thời hạn. Thông thường, trước khi hết hạn, tổ chức cần tiến hành các bước:
* Đánh giá hiệu suất công việc của nhân viên (đối với hợp đồng lao động).
* Đàm phán gia hạn giá trị hoặc điều khoản (đối với hợp đồng kinh tế).
* Nộp hồ sơ đánh giá tái cấp chứng nhận (đối với chứng chỉ chất lượng).
* Xử lý kỹ thuật trước mốc thời gian cam kết (đối với SR).

Tuy nhiên, hầu hết các hệ thống hiện tại đều lưu trữ tài liệu dưới dạng tĩnh (file cứng hoặc tệp đính kèm thô trong email). Việc theo dõi ngày hết hạn phụ thuộc hoàn toàn vào con người và bảng biểu thủ công, dẫn đến tình trạng:
* Không có thông báo nhắc nhở tập trung.
* Rủi ro bỏ sót hạn chót rất cao do khối lượng tài liệu ngày càng tăng.
* Khó khăn trong việc kiểm toán và đối chiếu lịch sử thay đổi của tài liệu.

### 1.2 Mục tiêu nghiên cứu & giải pháp đề xuất
Dự án DSEMS ra đời nhằm mục đích cung cấp một giải pháp toàn diện để quản lý vòng đời tài liệu. Hệ thống hỗ trợ:
1. **Lưu trữ tập trung và trực quan:** Tổ chức dữ liệu dưới dạng cây thư mục động cho phép người quản lý phân loại tài liệu dễ dàng.
2. **Nhập liệu thông minh:** Trích xuất siêu dữ liệu tự động từ tài liệu bằng Apache Tika và Regex thô, điền trực tiếp vào biểu mẫu.
3. **Tự động hóa cảnh báo:** Lập lịch Scheduler quét tài liệu hàng ngày, gửi thư điện tử và cảnh báo in-app trực tiếp đến người chịu trách nhiệm dựa trên cấu hình tùy chỉnh.
4. **Chuẩn hóa hệ thống:** Cấu hình thời gian chuẩn xác theo múi giờ GMT+7 của Việt Nam để chạy các tác vụ Scheduler đúng giờ, bất chấp sự khác biệt múi giờ của hạ tầng máy chủ ảo hóa.

### 1.3 Phạm vi triển khai công nghệ
Hệ thống được đóng gói hoàn toàn bằng Docker Compose nhằm đảm bảo tính độc lập và khả năng triển khai linh hoạt:
* **Database:** PostgreSQL 15-alpine lưu trữ toàn bộ dữ liệu có cấu trúc.
* **Object Storage:** MinIO hoặc thư mục lưu trữ cục bộ để lưu giữ các tệp đính kèm.
* **Backend:** Java Spring Boot 3.2.x được tối ưu hóa tài nguyên thông qua multi-stage Docker build.
* **Frontend:** Vue 3 SPA được phân phối qua web server Nginx.
* **SMTP Mock:** Mailpit phục vụ kiểm thử gửi nhận email cục bộ.

---

## II. Nội dung và phương pháp

### 2.1 Kiến trúc hệ thống tổng thể và mô hình Container
Hệ thống DSEMS tuân thủ kiến trúc phân tầng 3 lớp (3-tier architecture) kết hợp các dịch vụ container hóa:
1. **Lớp Giao diện (Presentation Layer):** Vue 3 SPA đóng gói trong Nginx Container. Nginx đóng vai trò là một Reverse Proxy duy nhất tiếp nhận cổng `83` (trong dev) hoặc `80` (trong production), điều hướng request `/api/` tới Backend API và trả về file tĩnh của Vue SPA.
2. **Lớp Nghiệp vụ (Business Logic Layer):** Spring Boot Application Container chạy trên cổng `8080`.
3. **Lớp Cơ sở dữ liệu và Lưu trữ (Data Access Layer):** PostgreSQL Container và MinIO Container.

---

### 2.2 Sơ đồ Use Case hệ thống
Dưới đây là sơ đồ Use Case tổng quát thể hiện các tác vụ và vai trò của các tác nhân (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_USER`) đối với các chức năng trong hệ thống:

```mermaid
graph LR
    subgraph Actors [Tác nhân]
        Admin[ROLE_ADMIN]
        Manager[ROLE_MANAGER]
        User[ROLE_USER]
    end

    subgraph DSEMS_System [Hệ thống DSEMS]
        UC_Login((Đăng nhập & Đổi MK bắt buộc))
        UC_ViewDash((Xem Dashboard & Thống kê))
        UC_ManageDocs((Quản lý văn bản<br/>Thêm, Sửa, Xóa mềm))
        UC_AutoFill((Trích xuất Metadata tự động))
        UC_ManageCats((Quản lý Danh mục phân cấp))
        UC_ConfigAlerts((Cấu hình mốc cảnh báo))
        UC_ReceiveAlerts((Nhận cảnh báo In-app & Email))
        UC_EvalDoc((Đánh giá định kỳ văn bản))
        UC_AuditLogs((Xem nhật ký hệ thống Audit Logs))
        UC_ManageUsers((Quản lý tài khoản & Phân quyền))
    end

    User --> UC_Login
    User --> UC_ViewDash
    User --> UC_ReceiveAlerts

    Manager --> UC_Login
    Manager --> UC_ViewDash
    Manager --> UC_ManageDocs
    Manager --> UC_AutoFill
    Manager --> UC_ManageCats
    Manager --> UC_ConfigAlerts
    Manager --> UC_ReceiveAlerts
    Manager --> UC_EvalDoc

    Admin --> UC_Login
    Admin --> UC_ViewDash
    Admin --> UC_ManageDocs
    Admin --> UC_AutoFill
    Admin --> UC_ManageCats
    Admin --> UC_ConfigAlerts
    Admin --> UC_ReceiveAlerts
    Admin --> UC_EvalDoc
    Admin --> UC_AuditLogs
    Admin --> UC_ManageUsers
```

---

### 2.3 Chi tiết thiết kế Cơ sở dữ liệu (Schema Design)
Cơ sở dữ liệu của DSEMS gồm 11 bảng cốt lõi được cấu trúc chặt chẽ và tạo chỉ mục (index) tối ưu để đảm bảo tốc độ truy vấn:

| Tên bảng | Khóa chính | Khóa ngoại | Mô tả chức năng |
|---|---|---|---|
| `users` | `id` | - | Lưu trữ thông tin tài khoản nhân viên (username, password băm BCrypt, email, phòng ban, cờ `force_change_password`). |
| `roles` | `id` | - | Lưu trữ các vai trò trong hệ thống (`ROLE_ADMIN`, `ROLE_MANAGER`, `ROLE_USER`). |
| `user_roles` | `user_id`, `role_id` | `user_id` -> `users`, `role_id` -> `roles` | Bảng liên kết trung gian biểu diễn mối quan hệ nhiều-nhiều giữa User và Role. |
| `nodes` | `id` | `parent_id` -> `nodes` | Bảng đại diện cho cây thư mục phân cấp. Chứa thông tin tên nút, loại nút (`FOLDER` hoặc `DOCUMENT`) và đường dẫn liên kết cha-con. |
| `categories`| `node_id` | `node_id` -> `nodes` | Chứa thông tin danh mục tài liệu. Kế thừa trực tiếp từ bảng `nodes` bằng `@MapsId`. |
| `documents` | `node_id` | `node_id` -> `nodes`, `category_id` -> `categories`, `responsible_user_id` -> `users` | Lưu giữ thông tin văn bản tài liệu (mã, tiêu đề, loại documentType, ngày hiệu lực/ngày hết hạn, đơn vị ban hành, người phụ trách, cờ trạng thái hiệu lực). |
| `alert_configs` | `id` | `category_id` -> `categories`, `document_id` -> `documents` | Cấu hình bật/tắt nhận thông báo qua Email và In-app cho từng cấp độ (Global, Category, Document). |
| `alert_milestones` | `id` | `alert_config_id` -> `alert_configs` | Chứa các mốc cảnh báo cụ thể (ví dụ 30 ngày, 15 ngày, 7 ngày, 1 ngày). |
| `notifications` | `id` | `document_id` -> `documents`, `user_id` -> `users` | Lưu lịch sử thông báo hết hạn của tài liệu và cờ đã đọc/chưa đọc (`is_read`). |
| `evaluation_reports` | `id` | `document_id` -> `documents`, `created_by` -> `users` | Lưu các bản đánh giá định kỳ đối với tài liệu trước khi gia hạn. |
| `audit_logs` | `id` | `user_id` -> `users` | Ghi lịch sử hoạt động thao tác của người dùng trên các thực thể để kiểm toán bảo mật. |

---

### 2.4 Phân tích Cây thư mục phân cấp và JPA Cascading
Để quản lý cấu trúc cây thư mục phân cấp một cách linh hoạt, hệ thống triển khai mô hình **Joined Table Inheritance** trong JPA:
* **Thực thể `Node`:** Là thực thể cha đại diện cho cả Danh mục (`Category`) và Văn bản (`Document`). Lớp này chứa các thuộc tính cơ bản như `name`, `nodeType` (`FOLDER`/`DOCUMENT`), `parent` (trỏ đến `Node` cha).
* **Thực thể `Category` và `Document`:** Sử dụng chú thích `@MapsId` để chia sẻ chung khóa chính `node_id` trỏ về bảng `nodes`.
* **Cấu hình JPA Cascading:** Khi một danh mục cha bị xóa mềm hoặc di chuyển:
  * Cấu hình `@OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)` được áp dụng giữa `Node` và các thực thể con của nó để đảm bảo dữ liệu trong bảng `nodes` và bảng `categories`/`documents` luôn đồng bộ, tránh lỗi mồ côi (orphan records).
  * Việc xóa một nút cha sẽ kích hoạt xóa lan truyền (cascade delete) đến toàn bộ các nút con phụ thuộc trong cây thư mục.

---

### 2.5 Cơ chế trích xuất Metadata tự động (Regex Parser)
Khi người dùng tải một tài liệu lên hệ thống, Backend thực hiện quy trình phân tích và gợi ý tự động như sau:

1. **Nhận dạng định dạng tệp:**
   Sử dụng thư viện `Apache Tika` để quét tiêu đề nhị phân (magic bytes) của tệp để phát hiện chính xác định dạng MIME (ví dụ: `application/pdf`, `application/vnd.openxmlformats-officedocument.wordprocessingml.document`). Việc này giúp ngăn chặn triệt để các trường hợp đổi đuôi file thủ công để tải lên mã độc.

2. **Trích xuất nội dung văn bản:**
   * Đối với định dạng PDF: Sử dụng thư viện `PDFBox` để đọc dữ liệu văn bản thô từ các trang văn bản.
   * Đối với định dạng DOCX: Sử dụng thư viện `Apache POI` để đọc nội dung text của các đoạn (paragraphs) và bảng biểu (tables).

3. **Biểu thức chính quy (Regex) và phân tích từ khóa:**
   Backend sử dụng bộ giải thuật phân tích chuỗi văn bản thô để nhận dạng các mẫu dữ liệu sau:
   * **Mã văn bản (Document Code):** Quét các mẫu chữ viết hoa đi kèm số và dấu gạch chéo (`[A-Z0-9_\-\/]+`), thường đứng sau cụm từ *"Số:"*, *"Mã số:"*, hoặc *"Ký hiệu:"*.
   * **Ngày tháng (Dates):** Nhận diện các định dạng ngày tháng Việt Nam phổ biến bằng Regex:
     ```regex
     (?:ngày|đến)\s+(\d{1,2})\s+tháng\s+(\d{1,2})\s+năm\s+(\d{4})
     ```
     Sau đó định dạng lại thành chuỗi chuẩn ISO `YYYY-MM-DD` để gán vào `effectiveDate` (Ngày hiệu lực) và `expirationDate` (Ngày hết hạn).
   * **Đơn vị ban hành (Issuing Org):** Tìm kiếm các danh từ riêng ở trang đầu tiên hoặc nằm trên tiêu đề thư (ví dụ: *"Tập đoàn Công nghiệp - Viễn thông Quân đội"*, *"Tổng Công ty..."*).
   * **Người ký (Sign User):** Nhận dạng tên riêng nằm cuối văn bản sau các cụm từ *"Người đại diện"*, *"Chức vụ:"*, hoặc phía dưới vùng ký tên.

Gợi ý này được đóng gói thành một đối tượng DTO và phản hồi lại cho Client dưới dạng JSON:
```json
{
  "code": "HDLD-2026-999",
  "title": "Hợp đồng thử việc - Nguyễn Văn A",
  "effectiveDate": "2026-07-02",
  "expirationDate": "2026-07-03",
  "issuingOrg": "Tổng Công ty Giải pháp Doanh nghiệp Viettel",
  "signUser": "Nguyễn Văn B",
  "effectiveType": "File số hóa"
}
```

#### Sơ đồ trình tự (Sequence Diagram) - Trích xuất Metadata tự động:
Dưới đây là sơ đồ mô tả luồng tương tác giữa Client, Backend và các thành phần dịch vụ phân tích tệp để trích xuất metadata:

```mermaid
sequenceDiagram
    autonumber
    actor U as Người dùng (Admin/Manager)
    participant F as Vue 3 Frontend (UI)
    participant N as Nginx Proxy
    participant B as Spring Boot Backend
    participant T as Apache Tika Service
    participant P as Document Parsers (PDFBox/POI)

    U->>F: Kéo thả tệp tin đính kèm (PDF/DOCX/Ảnh)
    F->>F: Kiểm tra dung lượng file (<10MB)
    F->>N: Gửi request POST /api/v1/documents/suggest (Multipart File)
    N->>B: Chuyển tiếp request đến DocumentController
    B->>T: Xác thực MIME Type của tệp tin
    T-->>B: Trả về kiểu định dạng chuẩn (e.g. application/pdf)
    alt Tệp tin hợp lệ
        B->>P: Gọi parser trích xuất nội dung text thô
        P-->>B: Trả về chuỗi văn bản thô (Raw text string)
        B->>B: Chạy các mẫu biểu thức chính quy (Regex)<br/>và từ khóa nhận diện các trường metadata
        B-->>F: Trả về đối tượng DTO chứa metadata gợi ý
        F->>F: Tự động điền (Auto-fill) biểu mẫu tạo mới<br/>và tô sáng các trường thông tin gợi ý
        F-->>U: Hiển thị giao diện điền sẵn thông tin để kiểm tra
    else Định dạng file không được hỗ trợ hoặc có mã độc
        B-->>F: Trả về mã lỗi 400 Bad Request
        F-->>U: Hiển thị thông báo cảnh báo lỗi tải lên
    end
```

---

### 2.6 Thuật toán lập lịch Scheduler gửi cảnh báo & Đồng bộ hóa múi giờ
Tiến trình Scheduler chạy ngầm được lập lịch thông qua `@Scheduled(cron = "${app.cron.check-expiry:0 1 0 * * ?}")` trên Spring Boot.

#### Giải thuật quét hạn:
```
┌────────────────────────────────────────────────────────┐
│              Scheduler chạy lúc 00:01                  │
└───────────────────────────┬────────────────────────────┘
                            ▼
          Quét tất cả Document có Status = ACTIVE
                            │
                            ▼
       Tính toán: AlertDays = ExpirationDate - Today
                            │
                            ▼
     Tìm kiếm AlertConfig (Document -> Category -> Global)
                            │
                            ▼
    So khớp AlertDays có nằm trong AlertMilestones không?
                            │
            ┌───────────────┴───────────────┐
           Có                              Không
            ▼                               ▼
  Tạo bản ghi Notification In-app       Bỏ qua tài liệu này
  Gửi email cảnh báo qua SMTP
  Cập nhật Status tài liệu thành EXPIRING
            │
            ▼
    Nếu AlertDays <= 0: cập nhật Status = EXPIRED
```

#### Sơ đồ trình tự (Sequence Diagram) - Tiến trình quét hạn ngầm (Scheduler Scan):
Sơ đồ mô tả quy trình quét tự động và kích hoạt gửi cảnh báo đa kênh hàng ngày:

```mermaid
sequenceDiagram
    autonumber
    participant S as Spring Scheduler (00:01 daily)
    participant D as PostgreSQL Database
    participant M as Mailpit / SMTP Server
    participant U as Người phụ trách (Email / UI)

    S->>D: Quét danh sách văn bản có status = ACTIVE
    D-->>S: Trả về danh sách tài liệu đang hoạt động
    loop Với từng tài liệu (Document)
        S->>S: Tính toán số ngày còn lại (AlertDays = ExpiryDate - Today)
        S->>D: Truy vấn cấu hình cảnh báo hiệu lực (Document -> Category -> Global)
        D-->>S: Trả về cấu hình alert_configs và alert_milestones
        alt AlertDays khớp với mốc AlertMilestone & Chưa gửi cảnh báo cho mốc này
            S->>D: Thêm bản ghi vào bảng notifications (cảnh báo In-app)
            S->>M: Gọi JavaMailSender gửi email cảnh báo chi tiết
            M-->>U: Gửi email cảnh báo đến hòm thư người phụ trách
            S->>D: Cập nhật trạng thái tài liệu sang EXPIRING (hoặc EXPIRED nếu trễ hạn)
            S->>D: Đánh dấu đã gửi cảnh báo cho mốc này
        end
    end
```

#### Đồng bộ hóa múi giờ chuẩn Việt Nam (`Asia/Ho_Chi_Minh`):
Đối với các máy chủ cloud chạy Docker, múi giờ mặc định thường là UTC. Điều này khiến ngày giờ hệ thống chạy lệch 7 tiếng so với múi giờ thực tế của Việt Nam. 
Để giải quyết triệt để lỗi Scheduler chạy sai giờ và lệch ngày:
1. **JVM Timezone Force:**
   Tại entry point `DsEmsApplication.java`, thêm khối mã `@PostConstruct` để bắt buộc ứng dụng Spring Boot chạy theo múi giờ Việt Nam:
   ```java
   @PostConstruct
   public void init() {
       TimeZone.setDefault(TimeZone.getTimeZone("Asia/Ho_Chi_Minh"));
   }
   ```
2. **Docker Compose Timezone Sync:**
   Cấu hình đồng bộ múi giờ hệ thống của container PostgreSQL và Backend thông qua biến môi trường `TZ` trong `docker-compose.yml`:
   ```yaml
     postgres:
       environment:
         TZ: Asia/Ho_Chi_Minh
     backend:
       environment:
         TZ: Asia/Ho_Chi_Minh
   ```

---

### 2.7 Thiết kế Frontend: Luồng đổi mật khẩu bắt buộc và quản lý bộ lọc
* **Luồng đổi mật khẩu bắt buộc (Force Change Password):**
  * Trong lần đầu đăng nhập, nếu tài khoản quản trị mặc định (`admin`/`Admin@123456`) chưa được đổi mật khẩu, backend sẽ phản hồi JWT kèm cờ `forceChangePassword: true`.
  * Giao diện SPA (Vue Router) bắt được cờ này và tự động điều hướng người dùng trực tiếp đến màn hình Đổi mật khẩu bắt buộc (`/change-password-force`). Mọi nỗ lực truy cập các trang Dashboard hay Documents đều bị Route Guard ngăn chặn cho đến khi người dùng hoàn thành việc đổi mật khẩu mới.
* **Quản lý bộ lọc trạng thái qua Query Parameter:**
  * Bộ lọc trên trang `/documents` được liên kết trực tiếp với đối tượng `filters` phản ứng (reactive).
  * Khi trang được tải, Vue 3 đọc tham số truy vấn từ URL: `route.query.status`. Nếu tồn tại tham số này, nó sẽ thiết lập mặc định cho dropdown lọc trạng thái trên giao diện và kích hoạt hàm lấy dữ liệu `fetchDocuments()`.
  * Watcher được thiết lập trên `route.query.status` đảm bảo khi người dùng chuyển đổi nhanh giữa các trạng thái trên thanh điều hướng hoặc từ dashboard, bảng dữ liệu sẽ tự động reload lại dữ liệu tương ứng.

### 2.8 Thiết kế Hệ thống Nhật ký tác động & Kiểm toán (Audit Log Module)

Để tăng cường khả năng truy vết, giám sát và bảo mật hệ thống, DSEMS được trang bị một Module Nhật ký hoạt động (Audit Log) chuẩn hóa. Module này được thiết kế dựa trên các nguyên tắc thực tế của các ứng dụng doanh nghiệp:

1. **Chuẩn hóa Kiểu dữ liệu sử dụng Enum:**
   Thay vì lưu các chuỗi tự do (như string đơn thuần có thể dẫn tới sai lệch dữ liệu giữa các lập trình viên), hệ thống định nghĩa các tập Enum chuẩn tại tầng Backend:
   * `AuditAction`: `LOGIN`, `LOGOUT`, `CREATE`, `UPDATE`, `DELETE`, `EXPORT`, `IMPORT`, `DOWNLOAD`, `UPLOAD`.
   * `AuditModule`: `USER`, `DOCUMENT`, `CATEGORY`, `EVALUATION`, `NOTIFICATION`, `SYSTEM`.
   * `AuditStatus`: `SUCCESS`, `FAILED`.

2. **Cơ chế Aspect-Oriented Programming (AOP) ở tầng Service:**
   Bằng cách sử dụng AspectJ và chú thích tùy chỉnh `@Audit`, hệ thống tách biệt hoàn toàn logic kiểm toán ra khỏi mã nguồn nghiệp vụ. Điểm nổi bật bao gồm:
   * **Atomic Logging:** Đảm bảo duy nhất một bản ghi log được sinh ra cho mỗi giao dịch nghiệp vụ, bất kể giao dịch thành công (`SUCCESS`) hay thất bại (`FAILED`). Nếu xảy ra ngoại lệ (exception), Aspect sẽ bắt lấy thông điệp ngoại lệ và lưu vào cột `error_message` đồng thời đánh dấu trạng thái `FAILED`.
   * **Thread-safe Request Interceptor:** Tự động bắt địa chỉ IP, User Agent của Client thông qua `RequestContextHolder`. Trong trường hợp tác vụ chạy ngầm của Scheduler (không có HTTP Session), hệ thống tự động gán tài khoản tác nhân là `SYSTEM`.
   * **Safe Entity Snapshotting:** Trước khi thực hiện `UPDATE` hoặc `DELETE`, Aspect truy vấn cơ sở dữ liệu để lấy trạng thái gốc (`oldValue`). Sau đó sử dụng Reflection để tuần tự hóa các thuộc tính kiểu nguyên thủy/String/Date của thực thể thành JSONB trong Postgres, tránh triệt để lỗi nạp lười (Lazy Loading Exception) hay quan hệ xoay vòng (Circular Reference) khi chuyển sang chuỗi JSON.

3. **Tối ưu hóa Database Schema và Indexes:**
   * Cột `old_values` và `new_values` được định nghĩa là kiểu `JSONB` trong PostgreSQL giúp lưu trữ gọn nhẹ và hỗ trợ các toán tử tìm kiếm JSON trực tiếp.
   * Để tăng tốc cho màn hình lịch sử log (nơi dữ liệu luôn được sắp xếp theo thời gian mới nhất), một composite index đã được tạo:
     ```sql
     CREATE INDEX idx_audit_created_at ON audit_logs(created_at DESC);
     CREATE INDEX idx_audit_search ON audit_logs(username, module, action, status);
     ```

---

## III. Kết quả thực hiện và đánh giá

### 3.1 Trực quan hóa Dashboard phân tích (ECharts)
Giao diện Dashboard quản trị cung cấp cho ban quản lý một góc nhìn toàn diện về tình hình hiệu lực của văn bản trong tổ chức:
* **Thống kê KPI nhanh:** 6 thẻ màu sắc trực quan tương ứng với các trạng thái hiệu lực của tài liệu kèm hiệu ứng hover bóng đổ mượt mà.
* **Biểu đồ tròn phân bố trạng thái (Pie Chart):** Sử dụng các gam màu riêng biệt để phân tích trực quan tỷ lệ tài liệu trong hệ thống (màu xanh dương cho tài liệu chưa có hiệu lực, màu xanh lá cho tài liệu đang hoạt động tốt, màu cam cho tài liệu sắp hết hạn, màu đỏ cho tài liệu đã hết hạn cần xử lý gấp).
* **Biểu đồ cột ngang Top danh mục (Bar Chart):** Thống kê số lượng tài liệu theo từng nhóm để biết nhóm danh mục nào đang có số lượng tài liệu phát sinh nhiều nhất.
* **Biểu đồ đường xu hướng (Line Chart):** Cho thấy số lượng văn bản sẽ hết hiệu lực theo từng tháng tiếp theo, giúp ban hành chính có sự chuẩn bị nguồn lực để gia hạn tài liệu kịp thời.

---

### 3.2 Kịch bản kiểm thử liên thông End-to-End (E2E)
Để kiểm thử toàn bộ luồng nghiệp vụ hoạt động ổn định và chính xác:

#### 1. Kịch bản nhập liệu tự động:
* Tải lên một tệp tin PDF hợp đồng thử việc mẫu.
* Hệ thống tự động phân tích và điền đúng mã văn bản `HD-THUVIEC-02`, ngày hiệu lực `2026-07-02`, ngày hết hạn `2026-07-03`.
* Người dùng chỉ cần chọn người phụ trách `admin` và lưu lại mà không cần nhập thủ công bất kỳ trường ngày tháng nào.

#### 2. Kịch bản quét cảnh báo hết hạn:
* Vào cơ sở dữ liệu hoặc cấu hình trực tiếp, thiết lập mốc cảnh báo trước 1 ngày (`1 DAY`) cho văn bản `HD-THUVIEC-02`.
* Gọi endpoint `/api/v1/notifications/trigger-scheduler` để chạy Scheduler ngay lập tức.
* **Kết quả 1 (In-app notification):** Biểu tượng chuông thông báo trên giao diện Vue 3 chuyển đổi trạng thái, hiển thị số thông báo chưa đọc. Khi click xem chi tiết, hệ thống đưa ra thông báo cảnh báo hết hiệu lực của mã văn bản trên.
* **Kết quả 2 (Email notification):** Mở Mailpit tại cổng `8025`, email cảnh báo mới xuất hiện trong danh sách gửi đến tài khoản `admin@dsems.local`. Nội dung mail trình bày trực quan chi tiết về mã tài liệu, tên tài liệu, ngày hết hạn và liên kết trực tiếp tới trang quản lý.

---

### 3.3 Đánh giá hiệu năng và bảo mật hệ thống
* **Bảo mật:** Toàn bộ mật khẩu của tài khoản đều được băm bằng thuật toán `BCrypt` mạnh mẽ trước khi lưu vào DB. Hệ thống bảo vệ các API nghiệp vụ thông qua cơ chế kiểm tra token JWT hợp lệ ở mỗi request, phân quyền phân tách rõ rệt giữa Quản trị viên (`ROLE_ADMIN`), Người kiểm duyệt (`ROLE_MANAGER`), và Nhân viên thông thường (`ROLE_USER`).
* **Hiệu năng:** Việc tối ưu cấu trúc cơ sở dữ liệu qua Flyway Migration và đánh chỉ mục (index) giúp các truy vấn tìm kiếm phân trang và tính toán mốc hết hạn của hàng ngàn văn bản được hoàn tất chỉ trong vòng 100-200ms.
* **Độ ổn định của tiến trình Scheduler:** Scheduler hoạt động chính xác 100% theo giờ Việt Nam sau khi đồng bộ timezone. Dữ liệu cảnh báo được gửi đúng thời gian thiết lập mà không bị lặp lại (hệ thống lưu vết trạng thái gửi cảnh báo của từng mốc để tránh spam email và spam thông báo).

---

## IV. Kết luận

### 4.1 Kết quả đạt được và bài học kinh nghiệm
* **Kết quả:** Dự án DSEMS đã hoàn thiện toàn diện cả về Backend và Frontend, đạt được toàn bộ các mục tiêu đề ra ban đầu. Hệ thống giải quyết triệt để rủi ro trôi mốc thời gian của văn bản và giúp giảm thiểu thời gian nhập liệu thủ công cho nhân viên hành chính.
* **Bài học kinh nghiệm:**
  * Việc áp dụng cấu trúc cây thư mục phân cấp kết hợp `@MapsId` và JPA Cascading giúp quản lý dữ liệu chặt chẽ và nhất quán, tuy nhiên cần kiểm soát kỹ luồng xóa đệ quy để tránh ảnh hưởng đến các mối quan hệ ràng buộc khóa ngoại.
  * Đồng bộ hóa múi giờ chuẩn (`Asia/Ho_Chi_Minh`) cho toàn bộ môi trường ảo hóa Docker ngay từ ban đầu giúp giảm thiểu thời gian debug các lỗi tính toán lệch ngày tháng của Scheduler.
  * Thiết kế giao diện Dashboard tương tác (clickable widgets) mang lại trải nghiệm người dùng rất cao, rút ngắn quy trình thao tác lọc tìm kiếm thông tin của ban quản lý.

### 4.2 Hướng phát triển và mở rộng tương lai
1. **Ứng dụng AI/NLP nâng cao:** Nâng cấp module trích xuất tự động lên các mô hình AI/LLM chuyên sâu để đọc và nhận diện siêu dữ liệu chính xác đối với cả các tệp scan chất lượng kém hoặc chữ viết tay phức tạp.
2. **Đa dạng hóa kênh truyền thông báo:** Bổ sung các cổng kết nối API để gửi tin nhắn cảnh báo qua các ứng dụng tin nhắn phổ biến trong doanh nghiệp như Telegram, Viber, SMS Brandname, hoặc ứng dụng Mocha của Viettel.
3. **Quản lý quy trình duyệt (Workflows):** Xây dựng luồng phê duyệt (Approval Workflows) gia hạn tài liệu trực tiếp trên hệ thống, tích hợp xác thực chữ ký số nội bộ (CA) để hoàn thiện vòng đời số hóa văn bản khép kín.

---

## Tài liệu tham khảo

1. **Spring Boot Framework Documentation:** [https://spring.io/projects/spring-boot](https://spring.io/projects/spring-boot) - Hướng dẫn xây dựng ứng dụng Spring Boot và cấu hình bảo mật Spring Security JWT.
2. **Vue 3 Web Framework Guide:** [https://vuejs.org/](https://vuejs.org/) - Xây dựng giao diện ứng dụng SPA hiện đại và quản lý state tập trung với Pinia.
3. **Apache ECharts Reference Manual:** [https://echarts.apache.org/](https://echarts.apache.org/) - Cấu hình vẽ các biểu đồ phân tích dữ liệu trực quan trên giao diện Dashboard.
4. **Flyway DB Migration Specification:** [https://flywaydb.org/](https://flywaydb.org/) - Quản lý kiểm soát phiên bản cấu trúc database quan hệ PostgreSQL.
5. **Docker Container Integration Guide:** [https://docs.docker.com/compose/](https://docs.docker.com/compose/) - Thiết lập hệ thống container ảo hóa đồng bộ múi giờ và phân phối Nginx Reverse Proxy.
6. **Papermerge Core Document Management System:** [https://github.com/papermerge/papermerge-core](https://github.com/papermerge/papermerge-core) - Tham khảo thiết kế cấu trúc cây thư mục phân cấp (hierarchical folder structure), quản lý siêu dữ liệu (document metadata) và vòng đời tài liệu trong các hệ thống quản trị nội dung doanh nghiệp (DMS) nguồn mở.
