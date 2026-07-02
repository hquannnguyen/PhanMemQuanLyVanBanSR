package com.dsems.controller;

import com.dsems.dto.ApiResponse;
import com.dsems.dto.LoginRequest;
import com.dsems.dto.TokenResponse;
import com.dsems.security.JwtTokenProvider;
import com.dsems.service.AuditLogService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import com.dsems.config.EndpointConfig;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(EndpointConfig.AUTH_BASE)
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtTokenProvider tokenProvider;
    private final AuditLogService auditLogService;

    public AuthController(AuthenticationManager authenticationManager, JwtTokenProvider tokenProvider, AuditLogService auditLogService) {
        this.authenticationManager = authenticationManager;
        this.tokenProvider = tokenProvider;
        this.auditLogService = auditLogService;
    }

    @PostMapping("/login")
    public ResponseEntity<ApiResponse<TokenResponse>> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(
                        loginRequest.getUsername(),
                        loginRequest.getPassword()
                )
        );

        SecurityContextHolder.getContext().setAuthentication(authentication);
        String jwt = tokenProvider.generateToken(authentication);
        
        // Ghi nhận Audit Log
        auditLogService.logAction(
            loginRequest.getUsername(),
            com.dsems.enums.AuditAction.LOGIN,
            com.dsems.enums.AuditModule.USER,
            null,
            null,
            null,
            com.dsems.enums.AuditStatus.SUCCESS,
            "Đăng nhập hệ thống",
            null
        );

        return ResponseEntity.ok(
                ApiResponse.success(new TokenResponse(jwt), "Đăng nhập thành công")
        );
    }
}
