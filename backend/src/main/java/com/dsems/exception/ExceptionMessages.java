package com.dsems.exception;

public final class ExceptionMessages {

    private ExceptionMessages() {
        // Prevent instantiation
    }

    // File errors
    public static final String FILE_EMPTY = "File tải lên không được để trống";
    public static final String FILE_INVALID_NAME = "Tên file không hợp lệ";
    public static final String FILE_FORBIDDEN_EXT = "Định dạng file .%s bị cấm tải lên hệ thống";
    public static final String FILE_UNSUPPORTED_TYPE = "Loại file không được hỗ trợ: %s";
    public static final String FILE_UNREADABLE = "Không thể đọc định dạng file thực tế: %s";
    public static final String FILE_PATH_TRAVERSAL = "Cannot store file outside current directory";
    public static final String FILE_STORE_ERROR = "Lỗi lưu file lên hệ thống: %s";
    public static final String FILE_NOT_FOUND = "Không thể tìm thấy file hoặc file không thể đọc: %s";
    public static final String FILE_PATH_INVALID = "Đường dẫn file không hợp lệ: %s";
    public static final String FILE_DELETE_ERROR = "Không thể xoá file vật lý: %s";

    // Document errors
    public static final String DOCUMENT_CODE_EXIST = "Mã văn bản đã tồn tại";
    public static final String DOCUMENT_DATE_INVALID = "Ngày hết hạn phải sau ngày hiệu lực";
    public static final String DOCUMENT_CATEGORY_DELETED = "Danh mục đã bị xoá";
    public static final String DOCUMENT_RESPONSIBLE_DISABLED = "Người chịu trách nhiệm đã bị vô hiệu hoá";
    public static final String DOCUMENT_NEW_DATE_INVALID = "Ngày hết hạn mới phải sau ngày hiệu lực mới";
    public static final String DOCUMENT_NOT_FOUND = "Không tìm thấy văn bản với ID: %d";
    public static final String DOCUMENT_RESPONSIBLE_NOT_FOUND = "Không tìm thấy người chịu trách nhiệm với ID: %d";
    public static final String DOCUMENT_FILE_NOT_FOUND = "Không tìm thấy file đính kèm với ID: %d";

    // Category errors
    public static final String CATEGORY_PARENT_DELETED = "Danh mục cha đã bị xoá";
    public static final String CATEGORY_NAME_EXIST = "Tên danh mục đã tồn tại trong cùng danh mục cha";
    public static final String CATEGORY_DELETED = "Danh mục đã bị xoá";
    public static final String CATEGORY_PARENT_SELF = "Danh mục cha không thể là chính nó";
    public static final String CATEGORY_DELETE_HAS_CHILDREN = "Không thể xoá danh mục vì có danh mục con đang hoạt động";
    public static final String CATEGORY_DELETE_HAS_DOCUMENTS = "Không thể xoá danh mục vì có văn bản đang hoạt động thuộc danh mục này";
    public static final String CATEGORY_NOT_FOUND = "Không tìm thấy danh mục với ID: %d";
    public static final String CATEGORY_PARENT_NOT_FOUND = "Không tìm thấy danh mục cha với ID: %d";

    // User errors
    public static final String USER_USERNAME_EXIST = "Tên đăng nhập đã tồn tại trong hệ thống";
    public static final String USER_EMAIL_EXIST = "Email đã tồn tại trong hệ thống";
    public static final String USER_EMAIL_USED = "Email đã được sử dụng bởi tài khoản khác";
    public static final String USER_PASSWORD_INCORRECT = "Mật khẩu hiện tại không chính xác";
    public static final String USER_NOT_FOUND = "Không tìm thấy người dùng với ID: %d";
    public static final String USER_ROLE_NOT_FOUND = "Không tìm thấy vai trò: %s";
    public static final String USER_USERNAME_NOT_FOUND = "Không tìm thấy người dùng với tài khoản: %s";

    // Notification errors
    public static final String NOTIFICATION_NOT_FOUND = "Không tìm thấy thông báo với ID: %d";

    // Evaluation errors
    public static final String EVALUATION_NOT_FOUND = "Không tìm thấy biên bản đánh giá với ID: %d";

    // Excel errors
    public static final String EXCEL_EXPORT_ERROR = "Lỗi tạo file Excel: %s";

    // Access denied errors
    public static final String ACCESS_DENIED_GENERIC = "Bạn không có quyền thực hiện chức năng này";
    public static final String ACCESS_DENIED_NOT_RESPONSIBLE = "Bạn không phải là người phụ trách văn bản này";
}
