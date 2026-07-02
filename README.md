# DSEMS – Document & SR Expiry Management System

Phần mềm Quản lý và Cảnh báo Hết hạn Văn bản/SR · Java Spring Boot 3 · Vue 3/React 18 · PostgreSQL 14 · Docker

---

## Yêu cầu môi trường (System Requirements)

### Chạy bằng Docker (Khuyến nghị cho cả Dev và Production)
Chỉ cần cài đặt Docker và Docker Compose trên máy chủ hoặc máy phát triển:
- **Docker**: Phiên bản 24.x trở lên (`docker --version`)
- **Docker Compose**: Phiên bản 2.x trở lên (`docker compose version`)

### Chạy phát triển cục bộ (Local Development không Docker)
Chỉ khi phát triển code trực tiếp, hot reload không chạy qua container:
- **Java JDK**: Phiên bản 17 (`java -version`)
- **Maven**: Phiên bản 3.9 trở lên (`mvn -version`)
- **Node.js**: Phiên bản 20.x trở lên (`node -v`)

---

## Bắt đầu nhanh (5 phút)

### Bước 1 – Clone và chuẩn bị biến môi trường

```bash
git clone <repo-url> dsems
cd dsems

# Tạo file .env từ template
cp .env.example .env
```

Mở `.env` và chỉnh ít nhất 2 giá trị:

```bash
# Thay bằng chuỗi ngẫu nhiên (chạy: openssl rand -base64 48)
JWT_SECRET=your-random-secret-here

# Mật khẩu DB (tùy ý)
DB_PASSWORD=your-db-password
```

#### Chi tiết các biến môi trường cấu hình:

| Biến môi trường | Giá trị mặc định | Mô tả | Môi trường áp dụng |
|---|---|---|---|
| `DB_NAME` | `dsems_db` | Tên cơ sở dữ liệu PostgreSQL. | Dev & Production |
| `DB_USERNAME` | `dsems_user` | Tài khoản kết nối cơ sở dữ liệu. | Dev & Production |
| `DB_PASSWORD` | `dsems_pass_change_me` | Mật khẩu cơ sở dữ liệu (cần thay bằng mật khẩu mạnh). | Dev & Production |
| `JWT_SECRET` | *(Chuỗi ngẫu nhiên dài)* | Khóa bí mật dùng để ký mã JWT Token (yêu cầu dài tối thiểu 32 ký tự). | Dev & Production |
| `JWT_EXPIRATION_MS` | `86400000` | Thời gian hết hạn của JWT Token (mặc định là 24 giờ, đơn vị mili-giây). | Dev & Production |
| `MAIL_HOST` | `smtp.gmail.com` | Địa chỉ máy chủ SMTP gửi mail. (Trong dev, container Mailpit tự cấu hình). | Production |
| `MAIL_PORT` | `587` | Cổng máy chủ SMTP (thường là 587 cho kết nối bảo mật TLS). | Production |
| `MAIL_USERNAME` | `noreply@dsems.local` | Email tài khoản gửi thông báo cảnh báo. | Production |
| `MAIL_PASSWORD` | *(Trống)* | Mật khẩu ứng dụng hoặc mật khẩu tài khoản SMTP tương ứng. | Production |
| `FILE_STORAGE_TYPE` | `LOCAL` | Phương thức lưu trữ tài liệu tải lên (`LOCAL` hoặc `MINIO`). | Dev & Production |
| `MINIO_ENDPOINT` | `http://minio:9000` | Điểm kết nối MinIO Client (nếu `FILE_STORAGE_TYPE=MINIO`). | Dev & Production |
| `MINIO_ACCESS_KEY` | `minioadmin` | Tài khoản quản trị MinIO Object Storage. | Dev & Production |
| `MINIO_SECRET_KEY` | `minioadmin` | Mật khẩu quản trị MinIO Object Storage. | Dev & Production |
| `MINIO_BUCKET` | `dsems-uploads` | Tên thùng lưu trữ tài liệu trong MinIO. | Dev & Production |
| `CORS_ORIGIN` | `http://localhost:5173` | Danh sách tên miền được phép gọi API (CORS config). | Dev & Production |
| `APP_TIMEZONE` | `Asia/Ho_Chi_Minh` | Múi giờ hệ thống của ứng dụng để ghi log và tính toán lịch scheduler. | Dev & Production |

### Bước 2 – Khởi tạo frontend (lần đầu)

```bash
cd frontend
npm install       # cài dependencies
cd ..
```

### Bước 3 – Chạy toàn bộ stack

```bash
docker compose up -d
```

Lần đầu chạy sẽ mất 3–5 phút (pull image, build). Theo dõi:

```bash
docker compose logs -f backend
```

Khi thấy `Started DsEmsApplication` → hệ thống sẵn sàng.

### Bước 4 – Kiểm tra

| Service | URL | Ghi chú |
|---|---|---|
| Frontend | http://localhost:80 | Đăng nhập: `admin` / `Admin@123456` |
| Backend API | http://localhost:8080/api/v1 | |
| Swagger UI | http://localhost:8080/swagger-ui/index.html | Kiểm tra tài liệu, chạy thử đầy đủ các API của hệ thống |
| Mailpit (email test) | http://localhost:8025 | Xem email cảnh báo |
| PostgreSQL | localhost:5432 | DB: dsems_db, user: dsems_user |

> ⚠ **Đổi mật khẩu admin ngay** sau lần đăng nhập đầu tiên!

---

## Cấu trúc thư mục

```
dsems/
├── docker-compose.yml          # Dev stack: postgres + mailpit + backend + frontend
├── docker-compose.prod.yml     # Production (thêm sau)
├── .env                        # Biến thực (KHÔNG commit lên git)
│
├── backend/                    # Spring Boot 3 application
│   ├── Dockerfile              # Multi-stage: Maven build → JRE run
│   ├── pom.xml                 # Dependencies
│   └── src/
│       └── main/
│           ├── java/com/dsems/
│           │   ├── DsEmsApplication.java       # Entry point
│           │   ├── config/                     # SecurityConfig, CorsConfig, AppConfig
│           │   ├── security/                   # JWT, Filter, UserDetailsService
│           │   ├── entity/                     # JPA Entities (User, Document, ...)
│           │   ├── repository/                 # Spring Data JPA Repositories
│           │   ├── service/                    # Business logic
│           │   ├── controller/                 # REST Controllers
│           │   ├── dto/                        # Request/Response DTOs
│           │   └── exception/                  # Custom exceptions, GlobalExceptionHandler
│           └── resources/
│               ├── application.yml             # Cấu hình ứng dụng
│               └── db/migration/               # Flyway SQL scripts
│                   ├── V1__init_schema.sql     # Tạo 11 bảng + indexes
│                   ├── V2__seed_roles.sql      # Insert 3 roles
│                   └── V3__seed_admin.sql      # Insert admin + global alert config
│
└── frontend/                   # Vue 3 (hoặc React 18) SPA
    ├── Dockerfile              # Node build → Nginx serve
    ├── nginx.conf              # Proxy /api/ → backend, SPA fallback
    ├── package.json
    └── src/
        ├── main.js / main.ts
        ├── router/
        ├── stores/             # Pinia (Vue) hoặc Redux (React)
        ├── services/           # Axios API calls
        ├── views/              # Trang chính
        └── components/         # UI components tái sử dụng
```

---

## Phát triển cục bộ (không Docker)

### Backend

```bash
cd backend

# Đảm bảo PostgreSQL đang chạy (chỉ DB, không cần toàn bộ stack)
docker compose up -d postgres mailpit

# Chạy Spring Boot với hot reload
mvn spring-boot:run \
  -Dspring-boot.run.jvmArguments="-Dspring.profiles.active=dev"
```

Backend chạy tại: http://localhost:8080

### Frontend (Vue 3 với Vite)

```bash
cd frontend

# Cài dependencies (lần đầu)
npm install

# Dev server với hot reload
npm run dev
```

Frontend dev server chạy tại: http://localhost:5173

> Axios đã được cấu hình proxy `/api` → `http://localhost:8080` trong `vite.config.ts`.

---

## Khởi tạo frontend từ đầu (nếu chưa có)

### Chọn Vue 3 (khuyến nghị cho dự án này)

```bash
cd dsems  # về root project

npm create vite@latest frontend -- --template vue-ts
cd frontend

# Cài thêm dependencies cần thiết
npm install \
  axios \
  pinia \
  vue-router \
  element-plus \
  @element-plus/icons-vue \
  echarts \
  vue-echarts \
  dayjs

# Dev dependencies
npm install -D \
  @types/node \
  unplugin-vue-components \
  unplugin-auto-import
```

### Hoặc React 18

```bash
npm create vite@latest frontend -- --template react-ts
cd frontend

npm install \
  axios \
  @reduxjs/toolkit \
  react-redux \
  react-router-dom \
  antd \
  echarts \
  echarts-for-react \
  dayjs
```

---

## Flyway Migration

Schema được quản lý tự động qua Flyway khi backend khởi động:

| File | Nội dung |
|---|---|
| `V1__init_schema.sql` | Tạo 11 bảng + constraints + indexes |
| `V2__seed_roles.sql` | Insert ROLE_ADMIN, ROLE_MANAGER, ROLE_USER |
| `V3__seed_admin.sql` | Insert admin mặc định + global alert config |

**Thêm migration mới:**

```bash
# Tạo file theo đúng pattern: V{n}__{mô tả}.sql
touch backend/src/main/resources/db/migration/V4__add_new_column.sql
```

> ⚠ **Không sửa file Vx đã chạy.** Flyway checksum sẽ lỗi. Chỉ thêm file Vx+1 mới.

---

## Tài khoản mặc định & Cơ chế Bảo mật mật khẩu

Khi hệ thống khởi chạy và khởi tạo cơ sở dữ liệu lần đầu tiên (qua các tệp migrations của Flyway), tài khoản quản trị viên mặc định sau sẽ được tự động tạo:

| Username | Mật khẩu mặc định | Vai trò mặc định | Trạng thái bảo mật |
|---|---|---|---|
| `admin` | `Admin@123456` | `ROLE_ADMIN` | **Bắt buộc đổi mật khẩu mới** (`forceChangePassword = true`) |

### Cơ chế đổi mật khẩu lần đầu:
- Khi người dùng đăng nhập bằng tài khoản `admin` và mật khẩu mặc định `Admin@123456`, API đăng nhập của backend sẽ trả về trường `forceChangePassword: true`.
- Giao diện người dùng (Frontend) sẽ ngay lập tức **ngăn chặn quyền truy cập** và tự động chuyển hướng người dùng đến màn hình **Đổi mật khẩu bắt buộc**.
- Sau khi đổi mật khẩu mới thành công, cờ `forceChangePassword` sẽ được cập nhật thành `false` ở cơ sở dữ liệu, cho phép người dùng đăng nhập bình thường vào hệ thống ở các lần sau.

### Tạo thêm người dùng mới:
Bạn có thể đăng nhập bằng tài khoản quản trị viên để tạo thêm các tài khoản nhân viên mới với các vai trò khác (`ROLE_MANAGER`, `ROLE_USER`) thông qua giao diện Quản lý người dùng, hoặc sử dụng các lệnh gọi REST API / Swagger UI:

```bash
# 1. Lấy token JWT bằng cách đăng nhập tài khoản admin
curl -X POST http://localhost:8080/api/v1/auth/login \
  -H "Content-Type: application/json" \
  -d '{"username":"admin","password":"Admin@123456"}'

# 2. Sử dụng token JWT đã lấy để tạo người dùng mới
curl -X POST http://localhost:8080/api/v1/users \
  -H "Authorization: Bearer <token>" \
  -H "Content-Type: application/json" \
  -d '{
    "username": "manager1",
    "password": "Manager@123",
    "email": "manager1@company.com",
    "fullName": "Nguyễn Văn A",
    "department": "Phòng Hành chính",
    "roles": ["ROLE_MANAGER"]
  }'
```

---

## Tài liệu API & Kiểm thử với Swagger UI

Hệ thống tích hợp công cụ **Swagger UI** (Springdoc OpenAPI v2) giúp lập trình viên kiểm thử nhanh chóng và tra cứu danh sách toàn bộ các API hiện có.

### 1. Địa chỉ truy cập Swagger UI:
- **Môi trường Development (Chạy trực tiếp / Docker)**:
  - URL: [http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- **Môi trường Production (Chạy qua Nginx Reverse Proxy)**:
  - URL: [http://localhost/swagger-ui/index.html](http://localhost/swagger-ui/index.html)

### 2. Danh sách các API chính có sẵn trên hệ thống:
Swagger UI hiển thị đầy đủ và chi tiết các Controller thực hiện nghiệp vụ bao gồm:
- **Authentication (`/api/v1/auth/**`)**: Thực hiện các yêu cầu Đăng nhập (`/login`), Buộc đổi mật khẩu lần đầu (`/change-password-force`), và Làm mới Token (`/refresh`).
- **Documents (`/api/v1/documents/**`)**: Quản lý danh sách, xem chi tiết, tạo mới, chỉnh sửa, xóa mềm tài liệu, gia hạn tài liệu (`/renew`), và quản lý file đính kèm.
- **Categories (`/api/v1/categories/**`)**: Quản lý các nhóm danh mục tài liệu (Văn bản pháp quy, SR, v.v.).
- **Users (`/api/v1/users/**`)**: Quản lý thông tin tài khoản, phân quyền và cấp quyền cho thành viên.
- **Alert Configs (`/api/v1/alert-configs/**`)**: Cấu hình các mốc ngày cảnh báo (Global, Category, Document) gửi thông báo In-app và Email.
- **Notifications (`/api/v1/notifications/**`)**: Lịch sử thông báo hết hạn của tài liệu và trạng thái Đã đọc / Chưa đọc.
- **Evaluation Reports (`/api/v1/documents/{documentId}/evaluations/**`)**: Quản lý biên bản đánh giá định kỳ của văn bản.
- **Dashboard (`/api/v1/dashboard/**`)**: Thống kê số liệu trực quan cho màn hình trang chủ (tổng số tài liệu, tỉ lệ cảnh báo, biểu đồ xu hướng).
- **Audit Logs (`/api/v1/audit-logs/**`)**: Ghi chép lịch sử hành vi người dùng đối với các thực thể để phục vụ công tác giám sát.

---

## Lệnh Docker hữu ích

```bash
# Khởi động
docker compose up -d

# Xem logs theo dõi
docker compose logs -f backend
docker compose logs -f frontend

# Dừng
docker compose down

# Dừng và xóa data (reset hoàn toàn)
docker compose down -v

# Rebuild sau khi thay đổi code
docker compose up -d --build backend

# Vào container postgres để query trực tiếp
docker exec -it dsems-postgres psql -U dsems_user -d dsems_db
```

---

## Hướng dẫn Sao lưu & Phục hồi (Backup & Restore)

Để đảm bảo an toàn dữ liệu, bạn nên thiết lập lịch sao lưu cơ sở dữ liệu PostgreSQL và các tệp đính kèm định kỳ. Dưới đây là các lệnh chi tiết:

### 1. Sao lưu Cơ sở dữ liệu (PostgreSQL)

Chúng ta sử dụng công cụ `pg_dump` để xuất dữ liệu ra file dạng nén Binary (`-Fc`). Lệnh này chạy trực tiếp thông qua container PostgreSQL:

#### A. Đối với môi trường Development (Container `dsems-postgres`):
```bash
# Tạo bản sao lưu DB
docker exec dsems-postgres pg_dump \
  -U dsems_user -d dsems_db -Fc \
  > dev_backup_$(date +%Y%m%d_%H%M%S).dump
```

#### B. Đối với môi trường Production (Container `dsems-postgres-prod`):
```bash
# Tạo bản sao lưu DB
docker exec dsems-postgres-prod pg_dump \
  -U dsems_user -d dsems_db -Fc \
  > prod_backup_$(date +%Y%m%d_%H%M%S).dump
```

---

### 2. Phục hồi Cơ sở dữ liệu (PostgreSQL)

Sử dụng lệnh `pg_restore` để khôi phục cấu trúc và dữ liệu từ tệp tin `.dump`. Cờ `-c` (clean) sẽ xóa các bảng cũ trước khi tạo lại.

#### A. Đối với môi trường Development:
```bash
# Khôi phục dữ liệu từ file backup
docker exec -i dsems-postgres pg_restore \
  -U dsems_user -d dsems_db -c \
  < dev_backup_file.dump
```

#### B. Đối với môi trường Production:
```bash
# Khôi phục dữ liệu từ file backup
docker exec -i dsems-postgres-prod pg_restore \
  -U dsems_user -d dsems_db -c \
  < prod_backup_file.dump
```

---

### 3. Sao lưu & Khôi phục Tệp tin đính kèm (Uploads)

Dữ liệu tệp tải lên được lưu giữ trong các Docker Volumes (`dsems_uploads_data` ở Dev, hoặc `dsems_uploads_prod_data` ở Prod).

#### A. Sao lưu file uploads:
```bash
# Dev Volume:
docker run --rm \
  -v dsems_uploads_data:/data \
  -v $(pwd):/backup \
  alpine tar czf /backup/dev_uploads_$(date +%Y%m%d).tar.gz -C /data .

# Prod Volume:
docker run --rm \
  -v dsems_uploads_prod_data:/data \
  -v $(pwd):/backup \
  alpine tar czf /backup/prod_uploads_$(date +%Y%m%d).tar.gz -C /data .
```

#### B. Khôi phục file uploads:
```bash
# Dev Volume:
docker run --rm \
  -v dsems_uploads_data:/data \
  -v $(pwd):/backup \
  alpine tar xzf /backup/dev_uploads_file.tar.gz -C /data

# Prod Volume:
docker run --rm \
  -v dsems_uploads_prod_data:/data \
  -v $(pwd):/backup \
  alpine tar xzf /backup/prod_uploads_file.tar.gz -C /data
```

---

## Troubleshooting

| Lỗi | Nguyên nhân | Giải pháp |
|---|---|---|
| `Connection refused 5432` | Postgres chưa ready | `docker compose up -d postgres` → đợi health check |
| `Flyway checksum mismatch` | Sửa file migration đã chạy | Restore file gốc hoặc `docker compose down -v` reset DB |
| `JWT secret too short` | JWT_SECRET < 32 ký tự | Tạo lại: `openssl rand -base64 48` |
| Port 8080 occupied | Process khác dùng port | `lsof -i :8080` → kill hoặc đổi port trong docker-compose.yml |
| Upload file bị từ chối | MIME type không hợp lệ | Kiểm tra file thực sự là PDF/DOCX/XLSX/JPG/PNG |
| Email không nhận được | Mailpit chưa chạy | `docker compose up -d mailpit` → kiểm tra http://localhost:8025 |

---

## Hướng dẫn Khởi chạy Dự án & Kiểm thử End-to-End (E2E)

### 1. Hướng dẫn khởi chạy dự án

Dự án hỗ trợ ba cách khởi chạy chính:
- **Cách A**: Chạy Development bằng Docker Compose (Mặc định).
- **Cách B**: Chạy cục bộ trực tiếp (Local Development).
- **Cách C**: Chạy Production bằng Docker Compose (Production Build).

#### Cách A: Chạy toàn bộ ứng dụng qua Docker Compose (Nhanh nhất)
1. Tạo tệp `.env` từ tệp `.env.example`:
   ```bash
   cp .env.example .env
   ```
   Chỉnh sửa giá trị `JWT_SECRET` (khóa ký mã JWT token) và `DB_PASSWORD` (mật khẩu PostgreSQL) bên trong tệp `.env`.
2. Khởi chạy toàn bộ stack:
   ```bash
   docker compose up -d
   ```
3. Truy cập hệ thống tại:
   - **Frontend**: [http://localhost:83](http://localhost:80)
   - **Backend API**: [http://localhost:8080/api/v1](http://localhost:8080/api/v1)
   - **Mailpit (Hòm thư test)**: [http://localhost:8025](http://localhost:8025)
   - **Swagger**: http://localhost:8080/swagger-ui/index.html
---

#### Cách C: Chạy trong môi trường Production (Docker Production Build)
Cách này tối ưu hóa việc đóng gói và phục vụ ứng dụng ở môi trường production thực tế:
- **Backend Dockerfile**: Multi-stage build (`maven:3.9-jdk17` để build mã nguồn và `eclipse-temurin:17-jre-alpine` để chạy file jar gọn nhẹ).
- **Frontend Dockerfile**: Multi-stage build (`node:20-alpine` để build static assets và `nginx:alpine` để chạy static web server).
- **Nginx configuration**: Nginx đóng vai trò là một Reverse Proxy duy nhất tiếp nhận cổng `80`:
  - Chuyển hướng các request `/api/` tới backend API container.
  - Phục vụ ứng dụng SPA (Vue/React) và hỗ trợ cơ chế SPA routing fallback (`try_files`).
  - Bật nén **Gzip** để giảm kích thước truyền tải dữ liệu.
- **docker-compose.prod.yml**:
  - Không khởi chạy dịch vụ Mailpit (dev).
  - Cấu hình SMTP thực tế (`MAIL_HOST`, `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`).
  - Sử dụng volumes độc lập để lưu trữ dữ liệu sản xuất: `postgres_prod_data`, `uploads_prod_data`, `minio_prod_data`.
  - Hỗ trợ kiểm tra sức khỏe dịch vụ (Health Check) tự động qua `/actuator/health` sử dụng lệnh `wget`.

**Các bước triển khai Production**:
1. Đảm bảo file `.env` đã được cấu hình các thông số bảo mật và SMTP thực tế:
   ```env
   # Database config
   DB_PASSWORD=your_secure_password
   
   # JWT secret
   JWT_SECRET=your_very_long_secure_secret_key
   
   # SMTP config thực tế
   MAIL_HOST=smtp.gmail.com
   MAIL_PORT=587
   MAIL_USERNAME=your_email@gmail.com
   MAIL_PASSWORD=your_app_password
   ```
2. Khởi chạy production stack (tiến hành build từ đầu):
   ```bash
   docker compose -f docker-compose.prod.yml up -d --build
   ```
3. Xem trạng thái các container và đảm bảo tất cả đều ở trạng thái `healthy`:
   ```bash
   docker compose -f docker-compose.prod.yml ps
   ```
4. Truy cập hệ thống trực tiếp tại cổng `80`: [http://localhost](http://localhost) (hoặc IP server/tên miền của bạn).

---

#### Cách B: Chạy cục bộ trực tiếp (Local Development)
Dành cho lập trình viên phát triển trực tiếp trên máy cục bộ với hot-reload.

1. **Khởi động Database & Mailpit**:
   ```bash
   docker compose up -d postgres mailpit
   ```
2. **Khởi động Backend (Spring Boot)**:
   ```bash
   cd backend
   # Build dự án
   mvn clean package -DskipTests
   # Chạy jar trên cổng 8081 với các biến môi trường
   DB_PASSWORD=your_db_password CORS_ORIGIN=http://localhost:5173,http://localhost:5174 java -jar -Dserver.port=8081 target/dsems-backend-1.0.0-SNAPSHOT.jar
   ```
3. **Khởi động Frontend (Vue 3 với Vite)**:
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Frontend dev server sẽ chạy tại địa chỉ: [http://localhost:5173](http://localhost:5173) (hoặc [http://localhost:5174](http://localhost:5174)).

---

### 2. Kiểm thử liên thông End-to-End (E2E)

Để kiểm tra toàn bộ luồng nghiệp vụ của hệ thống (Đăng nhập -> Quản lý văn bản -> Cảnh báo tự động -> Nhận email & thông báo in-app):

#### Bước 1: Đăng nhập hệ thống
1. Truy cập trang Đăng nhập [http://localhost:5173/login](http://localhost:5173/login) (hoặc cổng tương ứng).
2. Nhập tài khoản admin:
   - **Tài khoản**: `admin`
   - **Mật khẩu**: `Admin@123456`
3. Hệ thống sẽ tự động chuyển hướng yêu cầu đổi mật khẩu mới ở lần đầu đăng nhập. Hãy nhập mật khẩu mới và đăng nhập lại.

#### Bước 2: Tạo hoặc cập nhật văn bản sắp hết hạn
1. Vào mục **Quản lý văn bản** -> click **Thêm mới văn bản** (hoặc chọn cập nhật văn bản hiện có).
2. Tạo văn bản có các thông tin kiểm thử sau:
   - **Mã văn bản**: `DOC-TEST-001`
   - **Ngày hết hạn**: Chọn ngày cách thời điểm hiện tại đúng 30 ngày (hoặc các mốc 15, 7, 1 ngày).
   - **Người chịu trách nhiệm**: Chọn tài khoản quản trị viên hiện tại (đã được cấu hình email `admin@dsems.local`).
3. Lưu văn bản.

#### Bước 3: Cấu hình nhận thông báo
1. Truy cập trang **Cấu hình cảnh báo** (`/alert-configs`).
2. Đảm bảo cấu hình **Global** hoặc cấu hình danh mục/tài liệu của văn bản đó đã được kích hoạt cả 2 hình thức: **Thông báo trong ứng dụng (In-app)** và **Email**.

#### Bước 4: Kích hoạt Scheduler kiểm tra cảnh báo
Bình thường, Scheduler tự động chạy lúc 00:05 mỗi ngày để quét và gửi cảnh báo. Để test nhanh tức thì, bạn có thể thực hiện một trong hai cách:
- **Cách A**: Chạy các test case kiểm tra gửi thông báo trong bộ JUnit Test (`DatabaseTest.java` hoặc `BusinessLogicTest.java`).
- **Cách B**: Truy cập Endpoint test tạm thời trên backend (nếu có cấu hình endpoint test) để lập tức kích hoạt job kiểm tra cảnh báo hết hạn đối với văn bản `DOC-TEST-001`.

#### Bước 5: Xác nhận kết quả cảnh báo nhận được
1. **Kiểm tra Hòm thư email (Mailpit)**:
   - Mở Mailpit tại địa chỉ [http://localhost:8025](http://localhost:8025).
   - Xác nhận có email gửi tới `admin@dsems.local` với tiêu đề:
     `[DSEMS] Cảnh báo: Văn bản/SR sắp hết hạn - DOC-TEST-001`
   - Nội dung email hiển thị đúng thông tin của văn bản test sắp hết hạn.
2. **Kiểm tra thông báo trong ứng dụng (In-app)**:
   - Quay lại giao diện Frontend, bạn sẽ thấy biểu tượng chiếc chuông thông báo hiển thị số lượng badge màu đỏ tăng thêm.
   - Nhấp vào chuông để hiển thị danh sách thông báo chi tiết cho văn bản `DOC-TEST-001`.

---

## Công nghệ sử dụng

| Thành phần | Công nghệ |
|---|---|
| Backend | Java 17, Spring Boot 3.2, Spring Security, Spring Data JPA, Spring Scheduler |
| Database | PostgreSQL 15, Flyway 10 |
| Auth | JWT (jjwt 0.12), BCrypt |
| File | Apache Tika (MIME detect), Apache POI (Excel) |
| Email | Spring Mail + Mailpit (dev) |
| Frontend | Vue 3 + Vite hoặc React 18 + Vite |
| UI Library | Element Plus (Vue) hoặc Ant Design (React) |
| Charts | Apache ECharts |
| Container | Docker 24, Docker Compose 2, Nginx 1.25 |
