package org.visions.ems.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.AuthDtos.*;
import org.visions.ems.entity.RefreshToken;
import org.visions.ems.entity.User;
import org.visions.ems.exception.BadRequestException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.RefreshTokenRepository;
import org.visions.ems.repository.UserRepository;
import org.visions.ems.security.AccessScopeService;
import org.visions.ems.security.JwtService;
import org.visions.ems.security.UserPrincipal;
import org.visions.ems.util.LogSanitizer;

import java.time.Instant;
import java.util.Map;

@Service
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final AuthenticationManager authenticationManager;
    private final UserRepository userRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final JwtService jwtService;
    private final PasswordEncoder passwordEncoder;
    private final AccessScopeService accessScopeService;
    private final ActivityLogService activityLogService;

    public AuthService(
            AuthenticationManager authenticationManager,
            UserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            JwtService jwtService,
            PasswordEncoder passwordEncoder,
            AccessScopeService accessScopeService,
            ActivityLogService activityLogService
    ) {
        this.authenticationManager = authenticationManager;
        this.userRepository = userRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.jwtService = jwtService;
        this.passwordEncoder = passwordEncoder;
        this.accessScopeService = accessScopeService;
        this.activityLogService = activityLogService;
    }

    public AuthResponse login(LoginRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase();
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(normalizedEmail, request.password())
        );

        User user = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        log.info("Successful login for {} ({})", LogSanitizer.maskEmail(user.getEmail()), user.getRole());
        activityLogService.record(
                user.getId(), user.getEmail(), user.getRole().name(),
                "USER_LOGIN", "User", user.getId(),
                user.getFullName() + " signed in", Map.of("role", user.getRole().name())
        );

        return issueTokens(user);
    }

    public AuthResponse refresh(RefreshRequest request) {
        String hash = jwtService.hashRefreshToken(request.refreshToken().trim());
        RefreshToken stored = refreshTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));

        if (stored.isRevoked() || stored.getExpiresAt().isBefore(Instant.now())) {
            throw new BadCredentialsException("Refresh token expired or revoked");
        }

        User user = userRepository.findById(stored.getUserId())
                .orElseThrow(() -> new BadCredentialsException("User no longer exists"));
        if (!user.isActive()) {
            throw new BadCredentialsException("User account is inactive");
        }

        // Rotate refresh token
        stored.setRevoked(true);
        refreshTokenRepository.save(stored);
        return issueTokens(user);
    }

    public void logout(LogoutRequest request) {
        if (request != null && request.refreshToken() != null && !request.refreshToken().isBlank()) {
            String hash = jwtService.hashRefreshToken(request.refreshToken().trim());
            refreshTokenRepository.findByTokenHash(hash).ifPresent(token -> {
                token.setRevoked(true);
                refreshTokenRepository.save(token);
            });
        }
    }

    public UserSummary getCurrentUser() {
        UserPrincipal principal = accessScopeService.currentPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return toUserSummary(user);
    }

    public UserSummary updateMySettings(UpdateSettingsRequest request) {
        UserPrincipal principal = accessScopeService.currentPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() != null ? request.phone().trim() : null);
        if (request.preferredLanguage() != null && !request.preferredLanguage().isBlank()) {
            user.setPreferredLanguage(request.preferredLanguage().trim());
        }
        User saved = userRepository.save(user);
        activityLogService.recordCurrentActor("SETTINGS_UPDATED", "User", saved.getId(),
                "Updated profile settings", Map.of());
        return toUserSummary(saved);
    }

    public void changePassword(ChangePasswordRequest request) {
        UserPrincipal principal = accessScopeService.currentPrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Current password is incorrect");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userRepository.save(user);
        refreshTokenRepository.deleteByUserId(user.getId());
        activityLogService.recordCurrentActor("PASSWORD_CHANGED", "User", user.getId(),
                "Changed account password", Map.of());
    }

    private AuthResponse issueTokens(User user) {
        UserPrincipal principal = new UserPrincipal(user);
        String accessToken = jwtService.generateAccessToken(principal);
        String rawRefreshToken = jwtService.generateOpaqueRefreshToken();

        RefreshToken tokenDoc = new RefreshToken();
        tokenDoc.setTokenHash(jwtService.hashRefreshToken(rawRefreshToken));
        tokenDoc.setUserId(user.getId());
        tokenDoc.setExpiresAt(Instant.now().plusMillis(jwtService.getRefreshExpirationMs()));
        tokenDoc.setRevoked(false);
        refreshTokenRepository.save(tokenDoc);

        return new AuthResponse(
                accessToken,
                rawRefreshToken,
                "Bearer",
                jwtService.getAccessExpirationMs(),
                toUserSummary(user)
        );
    }

    public UserSummary toUserSummary(User user) {
        return new UserSummary(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                user.isActive(),
                user.getProfileId(),
                user.getPreferredLanguage(),
                user.getLastLoginAt()
        );
    }
}
