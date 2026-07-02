package com.dsems.controller;

import com.dsems.annotation.AuditAction;
import com.dsems.dto.*;
import com.dsems.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
import com.dsems.config.EndpointConfig;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping(EndpointConfig.USERS_BASE)
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @AuditAction(action = "VIEW_USERS", entityType = "USER")
    public ResponseEntity<ApiResponse<Page<UserResponse>>> getAllUsers(Pageable pageable) {
        Page<UserResponse> users = userService.getAllUsers(pageable);
        return ResponseEntity.ok(ApiResponse.success(users, "Lấy danh sách người dùng thành công"));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditAction(action = "GET_USER", entityType = "USER")
    public ResponseEntity<ApiResponse<UserResponse>> getUserById(@PathVariable Long id) {
        UserResponse user = userService.getUserById(id);
        return ResponseEntity.ok(ApiResponse.success(user, "Lấy chi tiết người dùng thành công"));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @AuditAction(action = "CREATE_USER", entityType = "USER")
    public ResponseEntity<ApiResponse<UserResponse>> createUser(@Valid @RequestBody CreateUserRequest request) {
        UserResponse user = userService.createUser(request);
        return ResponseEntity.ok(ApiResponse.success(user, "Tạo người dùng thành công"));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditAction(action = "UPDATE_USER", entityType = "USER")
    public ResponseEntity<ApiResponse<UserResponse>> updateUser(@PathVariable Long id, @Valid @RequestBody UpdateUserRequest request) {
        UserResponse user = userService.updateUser(id, request);
        return ResponseEntity.ok(ApiResponse.success(user, "Cập nhật người dùng thành công"));
    }

    @PatchMapping("/{id}/toggle-status")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditAction(action = "TOGGLE_USER_STATUS", entityType = "USER")
    public ResponseEntity<ApiResponse<UserResponse>> toggleUserStatus(@PathVariable Long id) {
        UserResponse user = userService.toggleUserStatus(id);
        return ResponseEntity.ok(ApiResponse.success(user, "Thay đổi trạng thái người dùng thành công"));
    }

    @PatchMapping("/{id}/reset-password")
    @PreAuthorize("hasRole('ADMIN')")
    @AuditAction(action = "RESET_PASSWORD", entityType = "USER")
    public ResponseEntity<ApiResponse<UserResponse>> resetPassword(@PathVariable Long id) {
        UserResponse user = userService.resetPassword(id);
        return ResponseEntity.ok(ApiResponse.success(user, "Mật khẩu đã được reset về mặc định: Reset@123456"));
    }

    @PutMapping("/profile")
    @AuditAction(action = "UPDATE_PROFILE", entityType = "USER")
    public ResponseEntity<ApiResponse<UserResponse>> updateProfile(@Valid @RequestBody UserProfileRequest request) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        UserResponse user = userService.updateProfile(currentUsername, request);
        return ResponseEntity.ok(ApiResponse.success(user, "Cập nhật thông tin cá nhân thành công"));
    }

    @PutMapping("/change-password")
    @AuditAction(action = "CHANGE_PASSWORD", entityType = "USER")
    public ResponseEntity<ApiResponse<Void>> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        userService.changePassword(currentUsername, request);
        return ResponseEntity.ok(ApiResponse.success(null, "Đổi mật khẩu thành công"));
    }

    @GetMapping("/me")
    public ResponseEntity<ApiResponse<UserResponse>> getCurrentUser() {
        String currentUsername = SecurityContextHolder.getContext().getAuthentication().getName();
        UserResponse user = userService.getUserByUsername(currentUsername);
        return ResponseEntity.ok(ApiResponse.success(user, "Lấy thông tin tài khoản hiện tại thành công"));
    }

    @GetMapping("/active")
    @AuditAction(action = "VIEW_ACTIVE_USERS", entityType = "USER")
    public ResponseEntity<ApiResponse<java.util.List<UserResponse>>> getActiveUsers() {
        java.util.List<UserResponse> users = userService.getActiveUsers();
        return ResponseEntity.ok(ApiResponse.success(users, "Lấy danh sách người dùng đang hoạt động thành công"));
    }
}
