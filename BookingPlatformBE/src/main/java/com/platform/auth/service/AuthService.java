package com.platform.auth.service;

import com.platform.auth.dto.AuthResponse;
import com.platform.auth.dto.LoginRequest;
import com.platform.auth.dto.RefreshTokenRequest;
import com.platform.auth.dto.RegisterRequest;
import com.platform.auth.entity.RefreshToken;
import com.platform.auth.repository.RefreshTokenRepository;
import com.platform.auth.security.JwtService;
import com.platform.common.enums.RoleName;
import com.platform.common.enums.UserStatus;
import com.platform.common.exception.BusinessException;
import com.platform.common.exception.ErrorCode;
import com.platform.role.entity.Role;
import com.platform.role.repository.RoleRepository;
import com.platform.user.entity.User;
import com.platform.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    @Value("${app.jwt.refresh-expiration-days}")
    private long refreshTokenExpirationDays;

    private final SecureRandom secureRandom = new SecureRandom();

    @Transactional
    public AuthResponse register(RegisterRequest request){
        String normalizedEmail = request.email().toLowerCase().trim();
        if(userRepository.existsByEmail(normalizedEmail)){
            throw new BusinessException(ErrorCode.CONFLICT, "Email already exists");
        }

        Role customerRole = roleRepository.findByName(RoleName.CUSTOMER)
                .orElseThrow(() -> new BusinessException(ErrorCode.INTERNAL_ERROR, "Default CUSTOMER role missing"));

        User user = User.builder()
                .fullName(request.fullName())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .phone(request.phone())
                .status(UserStatus.ACTIVE)
                .roles(Set.of(customerRole))
                .build();

        User savedUser = userRepository.save(user);
        return issueTokens(savedUser);
    }

    @Transactional
    public AuthResponse login(LoginRequest request){
        String normalizedEmail = request.email().toLowerCase().trim();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmail(normalizedEmail).orElseThrow(
                () -> new BusinessException(ErrorCode.UNAUTHORIZED,"Invalid email or password")
        );

        return issueTokens(user);
    }

    @Transactional
    public AuthResponse refreshToken(RefreshTokenRequest request) {
        String hash = hashToken(request.refreshToken());
        RefreshToken existing = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException(ErrorCode.UNAUTHORIZED, "Invalid refresh token"));

        if (existing.getRevokedAt() != null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Refresh token has already been revoked");
        }

        if (existing.getExpiresAt().isBefore(Instant.now())) {
            existing.setRevokedAt(Instant.now());
            refreshTokenRepository.save(existing);
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Refresh token has expired");
        }

        // Rotate: revoke old token before issuing a new pair
        existing.setRevokedAt(Instant.now());
        refreshTokenRepository.save(existing);

        return issueTokens(existing.getUser());
    }

    @Transactional
    public void logout(RefreshTokenRequest request) {
        String hash = hashToken(request.refreshToken());
        refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
            if (token.getRevokedAt() == null){
                token.setRevokedAt(Instant.now());
                refreshTokenRepository.save(token);
            }
        });
    }

    @Transactional(readOnly = true)
    public AuthResponse.UserSummaryResponse getCurrentUser(Authentication authentication){
        if(authentication == null || !authentication.isAuthenticated()){
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "Not authenticated");
        }

        User user = userRepository.findByEmail(authentication.getName()).orElseThrow(
                () -> new BusinessException(ErrorCode.RESOURCE_NOT_FOUND, "User not found")
        );
        return toUserSummary(user);
    }

    private AuthResponse issueTokens(User user){
        Instant now = Instant.now();
        String accessToken = jwtService.generateAccessToken(user);
        Instant accessExpiresAt = jwtService.getAccessTokenExpiration(now);

        String rawRefreshToken = generateOpaqueToken();
        RefreshToken refreshToken = RefreshToken.builder()
                .user(user)
                .tokenHash(hashToken(rawRefreshToken))
                .expiresAt(now.plus(refreshTokenExpirationDays, ChronoUnit.DAYS))
                .build();
        refreshTokenRepository.save(refreshToken);
        return new AuthResponse(accessToken, rawRefreshToken, "Bearer", accessExpiresAt, toUserSummary(user));
    }

    private AuthResponse.UserSummaryResponse toUserSummary(User user) {
        Set<String> roleNames = user.getRoles().stream()
                .map(r -> r.getName().name())
                .collect(Collectors.toSet());
        return new AuthResponse.UserSummaryResponse(
                user.getId(),
                user.getFullName(),
                user.getEmail(),
                roleNames
        );
    }
    private String generateOpaqueToken() {
        byte[] bytes = new byte[48];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private String hashToken(String rawToken) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] encoded = digest.digest(rawToken.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(encoded);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to hash token", ex);
        }
    }
}
