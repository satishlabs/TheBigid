package com.bigid.web;

import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.SocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Community", description = "Follows, mute, and block")
public class SocialController {

    private final SocialService socialService;
    private final CurrentUser currentUser;

    public SocialController(SocialService socialService, CurrentUser currentUser) {
        this.socialService = socialService;
        this.currentUser = currentUser;
    }

    @PostMapping("/users/{username}/follow")
    @Operation(summary = "Follow a member")
    public UserResponse follow(@PathVariable String username) {
        return socialService.followUser(currentUser.require(), username);
    }

    @DeleteMapping("/users/{username}/follow")
    @Operation(summary = "Unfollow a member")
    public UserResponse unfollow(@PathVariable String username) {
        return socialService.unfollowUser(currentUser.require(), username);
    }

    @PostMapping("/users/{username}/mute")
    @Operation(summary = "Mute a member")
    public UserResponse mute(@PathVariable String username) {
        return socialService.setRelation(currentUser.require(), username, "MUTE");
    }

    @PostMapping("/users/{username}/block")
    @Operation(summary = "Block a member")
    public UserResponse block(@PathVariable String username) {
        return socialService.setRelation(currentUser.require(), username, "BLOCK");
    }

    @DeleteMapping("/users/{username}/relation")
    @Operation(summary = "Clear mute or block")
    public UserResponse clearRelation(@PathVariable String username) {
        return socialService.clearRelation(currentUser.require(), username);
    }

    @GetMapping("/users/{username}/followers")
    @SecurityRequirements
    @Operation(summary = "List members who follow this user")
    public List<UserResponse> followers(@PathVariable String username) {
        return socialService.followers(username, currentUser.optional());
    }

    @GetMapping("/users/{username}/following")
    @SecurityRequirements
    @Operation(summary = "List members this user follows")
    public List<UserResponse> following(@PathVariable String username) {
        return socialService.following(username, currentUser.optional());
    }
}
