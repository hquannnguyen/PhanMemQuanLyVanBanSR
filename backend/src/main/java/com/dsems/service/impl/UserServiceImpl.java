package com.dsems.service.impl;

import com.dsems.dto.*;
import com.dsems.entity.Role;
import com.dsems.entity.User;
import com.dsems.exception.BusinessException;
import com.dsems.exception.ExceptionMessages;
import com.dsems.exception.NotFoundException;
import com.dsems.mapper.UserMapper;
import com.dsems.repository.RoleRepository;
import com.dsems.repository.UserRepository;
import com.dsems.service.UserService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.dsems.annotation.Audit;
import com.dsems.enums.AuditAction;
import com.dsems.enums.AuditModule;

import java.util.HashSet;
import java.util.Set;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserServiceImpl(UserRepository userRepository, RoleRepository roleRepository,
                            UserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.roleRepository = roleRepository;
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UserResponse> getAllUsers(Pageable pageable) {
        return userRepository.findAll(pageable)
                .map(userMapper::toResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserById(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_NOT_FOUND, id)));
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.CREATE, module = AuditModule.USER, description = "Tạo mới người dùng")
    public UserResponse createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BusinessException(ExceptionMessages.USER_USERNAME_EXIST);
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BusinessException(ExceptionMessages.USER_EMAIL_EXIST);
        }

        Set<Role> roles = new HashSet<>();
        for (String roleName : request.getRoles()) {
            Role role = roleRepository.findByRoleName(roleName)
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_ROLE_NOT_FOUND, roleName)));
            roles.add(role);
        }

        User user = User.builder()
                .username(request.getUsername())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .email(request.getEmail())
                .fullName(request.getFullName())
                .department(request.getDepartment())
                .roles(roles)
                .enabled(true)
                .forceChangePassword(false)
                .build();

        User savedUser = userRepository.save(user);
        return userMapper.toResponse(savedUser);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPDATE, module = AuditModule.USER, description = "Cập nhật thông tin người dùng")
    public UserResponse updateUser(Long id, UpdateUserRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_NOT_FOUND, id)));

        userRepository.findByEmail(request.getEmail()).ifPresent(existingUser -> {
            if (!existingUser.getId().equals(id)) {
                throw new BusinessException(ExceptionMessages.USER_EMAIL_USED);
            }
        });

        Set<Role> roles = new HashSet<>();
        for (String roleName : request.getRoles()) {
            Role role = roleRepository.findByRoleName(roleName)
                    .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_ROLE_NOT_FOUND, roleName)));
            roles.add(role);
        }

        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setDepartment(request.getDepartment());
        user.setRoles(roles);

        User updatedUser = userRepository.save(user);
        return userMapper.toResponse(updatedUser);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPDATE, module = AuditModule.USER, description = "Thay đổi trạng thái kích hoạt của người dùng")
    public UserResponse toggleUserStatus(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_NOT_FOUND, id)));

        user.setEnabled(!user.isEnabled());
        User updatedUser = userRepository.save(user);
        return userMapper.toResponse(updatedUser);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPDATE, module = AuditModule.USER, description = "Cập nhật hồ sơ cá nhân")
    public UserResponse updateProfile(String username, UserProfileRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_USERNAME_NOT_FOUND, username)));

        userRepository.findByEmail(request.getEmail()).ifPresent(existingUser -> {
            if (!existingUser.getId().equals(user.getId())) {
                throw new BusinessException(ExceptionMessages.USER_EMAIL_USED);
            }
        });

        user.setEmail(request.getEmail());
        user.setFullName(request.getFullName());
        user.setDepartment(request.getDepartment());

        User updatedUser = userRepository.save(user);
        return userMapper.toResponse(updatedUser);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPDATE, module = AuditModule.USER, description = "Đổi mật khẩu người dùng")
    public void changePassword(String username, ChangePasswordRequest request) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_USERNAME_NOT_FOUND, username)));

        if (!passwordEncoder.matches(request.getOldPassword(), user.getPasswordHash())) {
            throw new BusinessException(ExceptionMessages.USER_PASSWORD_INCORRECT);
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setForceChangePassword(false);
        userRepository.save(user);
    }

    @Override
    @Transactional
    @Audit(action = AuditAction.UPDATE, module = AuditModule.USER, description = "Reset mật khẩu người dùng về mặc định")
    public UserResponse resetPassword(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_NOT_FOUND, id)));

        user.setPasswordHash(passwordEncoder.encode("Reset@123456"));
        user.setForceChangePassword(true);
        User updatedUser = userRepository.save(user);
        return userMapper.toResponse(updatedUser);
    }

    @Override
    @Transactional(readOnly = true)
    public UserResponse getUserByUsername(String username) {
        User user = userRepository.findByUsername(username)
                .orElseThrow(() -> new NotFoundException(String.format(ExceptionMessages.USER_USERNAME_NOT_FOUND, username)));
        return userMapper.toResponse(user);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<UserResponse> getActiveUsers() {
        return userRepository.findAll().stream()
                .filter(User::isEnabled)
                .map(userMapper::toResponse)
                .toList();
    }
}
