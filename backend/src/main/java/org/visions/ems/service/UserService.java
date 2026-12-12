package org.visions.ems.service;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.visions.ems.dto.PagedResponse;
import org.visions.ems.dto.UserDtos.*;
import org.visions.ems.entity.Role;
import org.visions.ems.entity.User;
import org.visions.ems.exception.ConflictException;
import org.visions.ems.exception.ResourceNotFoundException;
import org.visions.ems.repository.RefreshTokenRepository;
import org.visions.ems.repository.UserRepository;

import java.util.Map;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final RefreshTokenRepository refreshTokenRepository;
    private final ActivityLogService activityLogService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            RefreshTokenRepository refreshTokenRepository,
            ActivityLogService activityLogService
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.refreshTokenRepository = refreshTokenRepository;
        this.activityLogService = activityLogService;
    }

    public PagedResponse<UserResponse> listUsers(String q, Role role, int page, int size) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<User> users;
        if (q != null && !q.isBlank()) {
            String term = q.trim();
            users = userRepository.findByFullNameContainingIgnoreCaseOrEmailContainingIgnoreCase(term, term, pageable);
        } else if (role != null) {
            users = userRepository.findByRole(role, pageable);
        } else {
            users = userRepository.findAll(pageable);
        }
        return PagedResponse.from(users.map(this::toResponse));
    }

    public UserResponse createUser(CreateUserRequest request) {
        String email = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("A user with this email already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setFullName(request.fullName().trim());
        user.setPhone(request.phone() != null ? request.phone().trim() : null);
        user.setRole(request.role());
        user.setActive(true);
        User saved = userRepository.save(user);

        activityLogService.recordCurrentActor("USER_CREATED", "User", saved.getId(),
                "Created user account for " + saved.getFullName() + " (" + saved.getRole() + ")",
                Map.of("role", saved.getRole().name()));
        return toResponse(saved);
    }

    public UserResponse updateStatus(String userId, boolean active) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setActive(active);
        User saved = userRepository.save(user);
        if (!active) {
            refreshTokenRepository.deleteByUserId(userId);
        }
        activityLogService.recordCurrentActor("USER_STATUS_CHANGED", "User", saved.getId(),
                (active ? "Activated" : "Deactivated") + " user " + saved.getFullName(),
                Map.of("active", active));
        return toResponse(saved);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getPhone(),
                user.getRole(),
                user.isActive(),
                user.getProfileId(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
