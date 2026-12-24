package com.bigid.web;

import com.bigid.dto.ApiDtos.AlertPrefsRequest;
import com.bigid.dto.ApiDtos.AvatarUpdateRequest;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.dto.ApiDtos.OnboardingRequest;
import com.bigid.dto.ApiDtos.PasswordChangeRequest;
import com.bigid.dto.ApiDtos.ProfileUpdateRequest;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.ProfileService;
import com.bigid.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Profiles, passwords, avatars, onboarding, and alerts")
public class UserController {

    private final UserService userService;
    private final ProfileService profiles;
    private final CurrentUser currentUser;

    public UserController(UserService userService, ProfileService profiles, CurrentUser currentUser) {
        this.userService = userService;
        this.profiles = profiles;
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current user")
    public UserResponse me() {
        var current = currentUser.require();
        return profiles.profile(current.getUsername(), current);
    }

    @GetMapping("/{username}")
    @SecurityRequirements
    @Operation(summary = "Get a public user profile")
    public UserResponse get(@PathVariable String username) {
        return profiles.profile(username, currentUser.optional());
    }

    @PutMapping("/me")
    @Operation(summary = "Update the current user's profile")
    public UserResponse update(@Valid @RequestBody ProfileUpdateRequest request) {
        var current = currentUser.require();
        userService.updateProfile(current, request);
        return profiles.profile(current.getUsername(), current);
    }

    @PutMapping("/me/password")
    @Operation(summary = "Change the current user's password")
    public MessageResponse password(@Valid @RequestBody PasswordChangeRequest request) {
        userService.changePassword(currentUser.require(), request);
        return new MessageResponse("Password updated");
    }

    @PutMapping("/me/avatar")
    @Operation(summary = "Update the current user's avatar path")
    public UserResponse avatar(@Valid @RequestBody AvatarUpdateRequest request) {
        var current = currentUser.require();
        userService.changeAvatar(current, request);
        return profiles.profile(current.getUsername(), current);
    }

    @PutMapping("/me/onboarding")
    @Operation(summary = "Complete onboarding")
    public UserResponse onboarding(@RequestBody OnboardingRequest request) {
        var current = currentUser.require();
        userService.completeOnboarding(current, request);
        return profiles.profile(current.getUsername(), current);
    }

    @PutMapping("/me/alerts")
    @Operation(summary = "Update nearby alert preferences")
    public UserResponse alerts(@RequestBody AlertPrefsRequest request) {
        var current = currentUser.require();
        userService.updateAlerts(current, request);
        return profiles.profile(current.getUsername(), current);
    }
}
