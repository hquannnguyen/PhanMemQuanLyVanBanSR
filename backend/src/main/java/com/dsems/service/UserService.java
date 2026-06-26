package com.dsems.service;

import com.dsems.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface UserService {
    Page<UserResponse> getAllUsers(Pageable pageable);
    UserResponse getUserById(Long id);
    UserResponse createUser(CreateUserRequest request);
    UserResponse updateUser(Long id, UpdateUserRequest request);
    UserResponse toggleUserStatus(Long id);
    UserResponse updateProfile(String username, UserProfileRequest request);
    void changePassword(String username, ChangePasswordRequest request);
    UserResponse resetPassword(Long id);
    UserResponse getUserByUsername(String username);
    java.util.List<UserResponse> getActiveUsers();
}
