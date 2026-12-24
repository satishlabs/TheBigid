package com.bigid.service;

import com.bigid.domain.AuthToken;
import com.bigid.domain.LocalMailbox;
import com.bigid.domain.UserAccount;
import com.bigid.dto.ApiDtos.MailboxItem;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import com.bigid.exception.ApiException;
import com.bigid.repo.AuthTokenRepository;
import com.bigid.repo.LocalMailboxRepository;
import com.bigid.repo.UserAccountRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AccountRecoveryService {

    private final UserAccountRepository users;
    private final AuthTokenRepository tokens;
    private final LocalMailboxRepository mailbox;
    private final PasswordEncoder passwordEncoder;
    private final EventPublisher events;

    public AccountRecoveryService(
            UserAccountRepository users,
            AuthTokenRepository tokens,
            LocalMailboxRepository mailbox,
            PasswordEncoder passwordEncoder,
            EventPublisher events) {
        this.users = users;
        this.tokens = tokens;
        this.mailbox = mailbox;
        this.passwordEncoder = passwordEncoder;
        this.events = events;
    }

    @Transactional
    public MessageResponse forgotPassword(String usernameOrEmail) {
        UserAccount user = findUser(usernameOrEmail);
        if (user != null) {
            String token = issue(user, "RESET", 2);
            deliver(user, "Reset your BIGID password", "Use this reset token: " + token, token);
            events.publish(EventPublisher.USERS, DomainEvent.of("PASSWORD_RESET_REQUESTED", user.getId(), user.getId(), null, user.getUsername()));
        }
        return new MessageResponse("If that account exists, a reset token was placed in the local mailbox");
    }

    @Transactional
    public MessageResponse resetPassword(String token, String newPassword) {
        AuthToken authToken = requireToken(token, "RESET");
        UserAccount user = users.findById(authToken.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        if (!newPassword.matches(".*[A-Za-z].*") || !newPassword.matches(".*\\d.*")) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Password must include a letter and a number");
        }
        user.setPasswordHash(passwordEncoder.encode(newPassword));
        user.setUpdatedAt(Instant.now());
        users.save(user);
        authToken.setUsedAt(Instant.now());
        tokens.save(authToken);
        return new MessageResponse("Password reset");
    }

    @Transactional
    public MessageResponse sendVerification(UserAccount user) {
        String token = issue(user, "VERIFY", 24);
        deliver(user, "Verify your BIGID email", "Use this verification token: " + token, token);
        return new MessageResponse("Verification token placed in the local mailbox");
    }

    @Transactional
    public MessageResponse verifyEmail(String token) {
        AuthToken authToken = requireToken(token, "VERIFY");
        UserAccount user = users.findById(authToken.getUserId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        user.setEmailVerified(true);
        user.setUpdatedAt(Instant.now());
        users.save(user);
        authToken.setUsedAt(Instant.now());
        tokens.save(authToken);
        events.publish(EventPublisher.USERS, DomainEvent.of("EMAIL_VERIFIED", user.getId(), user.getId(), null, user.getUsername()));
        return new MessageResponse("Email verified");
    }

    public List<MailboxItem> mailbox() {
        return mailbox.findTop20ByOrderByCreatedAtDesc().stream()
                .map(item -> new MailboxItem(item.getRecipient(), item.getSubject(), item.getBody(), item.getToken(), item.getCreatedAt()))
                .toList();
    }

    public String issue(UserAccount user, String kind, int hours) {
        AuthToken authToken = new AuthToken();
        authToken.setUserId(user.getId());
        authToken.setToken(UUID.randomUUID().toString().replace("-", ""));
        authToken.setKind(kind);
        authToken.setExpiresAt(Instant.now().plus(hours, ChronoUnit.HOURS));
        tokens.save(authToken);
        return authToken.getToken();
    }

    private void deliver(UserAccount user, String subject, String body, String token) {
        LocalMailbox item = new LocalMailbox();
        item.setRecipient(user.getEmail() == null ? user.getUsername() : user.getEmail());
        item.setSubject(subject);
        item.setBody(body);
        item.setToken(token);
        mailbox.save(item);
    }

    private AuthToken requireToken(String token, String kind) {
        AuthToken authToken = tokens.findByTokenAndKind(token, kind)
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired token"));
        if (authToken.getUsedAt() != null || authToken.getExpiresAt().isBefore(Instant.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid or expired token");
        }
        return authToken;
    }

    private UserAccount findUser(String usernameOrEmail) {
        if (usernameOrEmail == null || usernameOrEmail.isBlank()) {
            return null;
        }
        return users.findByUsername(usernameOrEmail.trim())
                .or(() -> users.findByEmailIgnoreCase(usernameOrEmail.trim()))
                .orElse(null);
    }
}
