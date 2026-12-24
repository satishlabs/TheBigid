package com.bigid.web;

import com.bigid.dto.ApiDtos.ForgotPasswordRequest;
import com.bigid.dto.ApiDtos.MailboxItem;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.dto.ApiDtos.ResetPasswordRequest;
import com.bigid.dto.ApiDtos.VerifyEmailRequest;
import com.bigid.security.CurrentUser;
import com.bigid.service.AccountRecoveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Account recovery", description = "Password reset, email verification, and the local mailbox")
public class RecoveryController {

    private final AccountRecoveryService recovery;
    private final CurrentUser currentUser;

    public RecoveryController(AccountRecoveryService recovery, CurrentUser currentUser) {
        this.recovery = recovery;
        this.currentUser = currentUser;
    }

    @PostMapping("/forgot-password")
    @SecurityRequirements
    @Operation(summary = "Request a password reset token")
    public MessageResponse forgot(@Valid @RequestBody ForgotPasswordRequest request) {
        return recovery.forgotPassword(request.usernameOrEmail());
    }

    @PostMapping("/reset-password")
    @SecurityRequirements
    @Operation(summary = "Reset a password with a token")
    public MessageResponse reset(@Valid @RequestBody ResetPasswordRequest request) {
        return recovery.resetPassword(request.token(), request.newPassword());
    }

    @PostMapping("/verify-email/send")
    @Operation(summary = "Send an email verification token")
    public MessageResponse sendVerify() {
        return recovery.sendVerification(currentUser.require());
    }

    @PostMapping("/verify-email")
    @SecurityRequirements
    @Operation(summary = "Verify email with a token")
    public MessageResponse verify(@Valid @RequestBody VerifyEmailRequest request) {
        return recovery.verifyEmail(request.token());
    }

    @GetMapping("/mailbox")
    @SecurityRequirements
    @Operation(summary = "Read the local development mailbox")
    public List<MailboxItem> mailbox() {
        return recovery.mailbox();
    }
}
