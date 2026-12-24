package com.platform.auth.controller;

import com.platform.auth.dto.AuthResponse;
import com.platform.auth.dto.LoginRequest;
import com.platform.auth.dto.RefreshTokenRequest;
import com.platform.auth.dto.RegisterRequest;
import com.platform.auth.service.AuthService;
import com.platform.common.response.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/register")
    public ApiResponse<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        AuthResponse response = authService.register(request);
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()),"User registered successfully", response);
    }

    @PostMapping("/login")
    public ApiResponse<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        AuthResponse response = authService.login(request);
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Login successful", response);
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthResponse> refresh(@Valid @RequestBody RefreshTokenRequest request) {
        AuthResponse response = authService.refreshToken(request);
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Token refreshed", response);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(@Valid @RequestBody RefreshTokenRequest request) {
        authService.logout(request);
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Logged out successfully", null);
    }

    @GetMapping("/me")
    public ApiResponse<AuthResponse.UserSummaryResponse> me(Authentication authentication) {
        return ApiResponse.success(String.valueOf(HttpStatus.OK.value()), "Current user", authService.getCurrentUser(authentication));
    }
}
