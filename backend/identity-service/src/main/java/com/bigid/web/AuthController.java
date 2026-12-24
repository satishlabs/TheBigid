package com.bigid.web;

import com.bigid.dto.ApiDtos.AuthResponse;
import com.bigid.dto.ApiDtos.LoginRequest;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.dto.ApiDtos.RegisterRequest;
import com.bigid.security.CurrentUser;
import com.bigid.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Tag(name = "Auth", description = "Registration, login, and logout")
public class AuthController {

    private final AuthService authService;
    private final CurrentUser currentUser;

    public AuthController(AuthService authService, CurrentUser currentUser) {
        this.authService = authService;
        this.currentUser = currentUser;
    }

    @PostMapping("/register")
    @SecurityRequirements
    @Operation(summary = "Register a new user", description = "Requires username, password, matching confirmation, email, date of birth, location, and country. Returns a JWT plus the public user profile.")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.register(request);
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Log in", description = "Authenticates with username and password and returns a JWT.")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/logout")
    @Operation(summary = "Log out", description = "Records logout time for the current user. Discard the JWT on the client.")
    public MessageResponse logout() {
        authService.logout(currentUser.require());
        return new MessageResponse("Logged out");
    }
}
