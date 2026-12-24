package com.bigid.web;

import com.bigid.dto.ApiDtos.AvatarUpdateRequest;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.dto.ApiDtos.PasswordChangeRequest;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.dto.ApiDtos.ProfileUpdateRequest;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.PostService;
import com.bigid.service.SocialService;
import com.bigid.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Tag(name = "Users", description = "Profiles, passwords, avatars, and user posts")
public class UserController {

    private final UserService userService;
    private final PostService postService;
    private final SocialService socialService;
    private final CurrentUser currentUser;

    public UserController(UserService userService, PostService postService, SocialService socialService, CurrentUser currentUser) {
        this.userService = userService;
        this.postService = postService;
        this.socialService = socialService;
        this.currentUser = currentUser;
    }

    @GetMapping("/me")
    @Operation(summary = "Get the current user")
    public UserResponse me() {
        var current = currentUser.require();
        return socialService.profile(current.getUsername(), current);
    }

    @GetMapping("/{username}")
    @SecurityRequirements
    @Operation(summary = "Get a public user profile")
    public UserResponse get(@PathVariable String username) {
        return socialService.profile(username, currentUser.optional());
    }

    @PutMapping("/me")
    @Operation(summary = "Update the current user's profile")
    public UserResponse update(@Valid @RequestBody ProfileUpdateRequest request) {
        return userService.updateProfile(currentUser.require(), request);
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
        return userService.changeAvatar(currentUser.require(), request);
    }

    @GetMapping("/{username}/posts")
    @SecurityRequirements
    @Operation(summary = "List posts created by a user")
    public List<PostResponse> posts(@PathVariable String username) {
        return postService.userPosts(username, currentUser.optional());
    }

    @GetMapping("/{username}/followers")
    @SecurityRequirements
    @Operation(summary = "List members who follow this user")
    public List<UserResponse> followers(@PathVariable String username) {
        return socialService.followers(username, currentUser.optional());
    }

    @GetMapping("/{username}/following")
    @SecurityRequirements
    @Operation(summary = "List members this user follows")
    public List<UserResponse> following(@PathVariable String username) {
        return socialService.following(username, currentUser.optional());
    }

    @GetMapping("/me/commented-posts")
    @Operation(summary = "List posts the current user commented on")
    public List<PostResponse> commented() {
        return postService.commentedPosts(currentUser.require());
    }
}
