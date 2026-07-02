package com.dsems.exception;

import com.dsems.dto.ApiResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.HashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiResponse<Map<String, String>>> handleValidationExceptions(MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach((error) -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });

        String message = ex.getBindingResult().getFieldErrors().stream()
                .map(FieldError::getDefaultMessage)
                .collect(Collectors.joining(", "));

        log.warn("[VALIDATION EXCEPTION] Failed validating request parameters: {}", message);

        ApiResponse<Map<String, String>> response = ApiResponse.<Map<String, String>>builder()
                .status("error")
                .message("Dữ liệu không hợp lệ: " + message)
                .data(errors)
                .build();

        return ResponseEntity.badRequest().body(response);
    }

    @ExceptionHandler(BadCredentialsException.class)
    public ResponseEntity<ApiResponse<Void>> handleBadCredentialsException(BadCredentialsException ex) {
        log.warn("[BAD CREDENTIALS EXCEPTION] Authentication failed due to incorrect username or password");
        ApiResponse<Void> response = ApiResponse.error("Tên đăng nhập hoặc mật khẩu không chính xác");
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<ApiResponse<Void>> handleDisabledException(DisabledException ex) {
        log.warn("[DISABLED EXCEPTION] Attempted login to a disabled account");
        ApiResponse<Void> response = ApiResponse.error("Tài khoản của bạn đã bị vô hiệu hoá");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ApiResponse<Void>> handleAuthenticationException(AuthenticationException ex) {
        log.warn("[AUTHENTICATION EXCEPTION] Authentication failed: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error("Xác thực thất bại: " + ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiResponse<Void>> handleAccessDeniedException(AccessDeniedException ex) {
        log.warn("[ACCESS DENIED EXCEPTION] Unauthorized attempt to access resource: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error("Bạn không có quyền thực hiện chức năng này");
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
    }

    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleNotFoundException(NotFoundException ex) {
        log.warn("[NOT FOUND EXCEPTION] Resource not found: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiResponse<Void>> handleBusinessException(BusinessException ex) {
        log.warn("[BUSINESS EXCEPTION] Rule violation: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body(response);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleConstraintViolationException(ConstraintViolationException ex) {
        log.warn("[CONSTRAINT VIOLATION EXCEPTION] DB Constraint violated: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error("Vi phạm ràng buộc dữ liệu: " + ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(jakarta.validation.ValidationException.class)
    public ResponseEntity<ApiResponse<Void>> handleValidationException(jakarta.validation.ValidationException ex) {
        log.warn("[VALIDATION EXCEPTION] Validation rule failed: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error("Lỗi xác thực dữ liệu: " + ex.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(response);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiResponse<Void>> handleDataIntegrityViolationException(DataIntegrityViolationException ex) {
        log.warn("[DATA INTEGRITY VIOLATION] Database integrity violation: ", ex);
        
        String mostSpecificMessage = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : "";
        String friendlyMessage = "Lỗi ràng buộc dữ liệu hoặc trùng lặp khoá chính/khoá duy nhất.";
        
        if (mostSpecificMessage != null && !mostSpecificMessage.isEmpty()) {
            if (mostSpecificMessage.contains("uq_documents_code")) {
                friendlyMessage = "Mã văn bản đã tồn tại trong hệ thống. Vui lòng chọn mã khác.";
            } else if (mostSpecificMessage.contains("uq_users_username")) {
                friendlyMessage = "Tên đăng nhập đã tồn tại trong hệ thống.";
            } else if (mostSpecificMessage.contains("uq_users_email")) {
                friendlyMessage = "Địa chỉ email đã tồn tại trong hệ thống.";
            } else if (mostSpecificMessage.contains("uq_roles_name")) {
                friendlyMessage = "Tên vai trò đã tồn tại.";
            } else if (mostSpecificMessage.contains("uq_categories_name_parent")) {
                friendlyMessage = "Tên danh mục đã tồn tại trong cùng cấp thư mục này.";
            } else if (mostSpecificMessage.contains("uq_global_config")) {
                friendlyMessage = "Cấu hình cảnh báo toàn hệ thống đã tồn tại.";
            } else if (mostSpecificMessage.contains("uq_category_config")) {
                friendlyMessage = "Cấu hình cảnh báo cho danh mục này đã tồn tại.";
            } else if (mostSpecificMessage.contains("uq_document_config")) {
                friendlyMessage = "Cấu hình cảnh báo cho văn bản này đã tồn tại.";
            }
        }
        
        ApiResponse<Void> response = ApiResponse.error(friendlyMessage);
        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }

    @ExceptionHandler(UsernameNotFoundException.class)
    public ResponseEntity<ApiResponse<Void>> handleUsernameNotFoundException(UsernameNotFoundException ex) {
        log.warn("[USERNAME NOT FOUND] User not found: {}", ex.getMessage());
        ApiResponse<Void> response = ApiResponse.error(ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiResponse<Void>> handleAllExceptions(Exception ex) {
        log.error("[SYSTEM ERROR] Unhandled exception occurred: ", ex);
        ApiResponse<Void> response = ApiResponse.error("Hệ thống gặp lỗi nghiêm trọng: " + ex.getMessage());
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
    }
}
