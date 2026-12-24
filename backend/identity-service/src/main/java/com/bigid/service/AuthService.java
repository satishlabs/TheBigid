package com.bigid.service;

import com.bigid.domain.UserAccount;
import com.bigid.dto.ApiDtos.AuthResponse;
import com.bigid.dto.ApiDtos.LoginRequest;
import com.bigid.dto.ApiDtos.RegisterRequest;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.exception.ApiException;
import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import com.bigid.repo.UserAccountRepository;
import com.bigid.security.JwtService;
import java.time.Instant;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AccountRecoveryService recovery;
    private final EventPublisher events;

    public AuthService(
            UserAccountRepository users,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AccountRecoveryService recovery,
            EventPublisher events) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.recovery = recovery;
        this.events = events;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        if (!request.password().equals(request.passwordConfirm())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Passwords do not match");
        }
        if (!request.password().matches(".*[A-Za-z].*") || !request.password().matches(".*\\d.*")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must include a letter and a number");
        }
        if (request.dateOfBirth().isAfter(LocalDate.now().minusYears(13))) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You must be at least 13 years old");
        }
        if (users.existsByUsername(request.username())) {
            throw new ApiException(HttpStatus.CONFLICT, "Username is already taken");
        }
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        UserAccount user = new UserAccount();
        user.setUsername(request.username());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setEmail(request.email());
        user.setDateOfBirth(request.dateOfBirth());
        user.setLocation(request.location());
        user.setCountry(request.country());
        user.setLongitude(request.longitude());
        user.setLatitude(request.latitude());
        user.setAvatarPath(request.avatarPath());
        user.setLastLoginAt(Instant.now());
        users.save(user);
        recovery.sendVerification(user);
        events.publish(EventPublisher.USERS, DomainEvent.of("USER_REGISTERED", user.getId(), user.getId(), null, user.getUsername()));
        return new AuthResponse(jwtService.issue(user), toUser(user));
    }

    @Transactional
    public AuthResponse login(LoginRequest request) {
        UserAccount user = users.findByUsername(request.username())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        user.setLastLoginAt(Instant.now());
        users.save(user);
        return new AuthResponse(jwtService.issue(user), toUser(user));
    }

    @Transactional
    public void logout(UserAccount user) {
        UserAccount managed = users.findById(user.getId()).orElse(user);
        managed.setLastLogoutAt(Instant.now());
        users.save(managed);
    }

    public static UserResponse toUser(UserAccount user) {
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getLocation(),
                user.getCountry(),
                user.getLongitude(),
                user.getLatitude(),
                user.getUserType(),
                user.getAvatarPath(),
                user.getDateOfBirth(),
                user.getNotificationCount(),
                user.getPushAvailable(),
                user.getCreatedAt(),
                0,
                0,
                0,
                false,
                false,
                false,
                "NONE",
                0,
                user.isEmailVerified(),
                user.isOnboardingComplete(),
                user.isNearbyAlerts(),
                user.getNearbyRadiusKm());
    }
}
