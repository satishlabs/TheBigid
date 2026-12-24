package com.bigid.web;

import com.bigid.dto.ApiDtos.CityFollowRequest;
import com.bigid.dto.ApiDtos.CityFollowResponse;
import com.bigid.dto.ApiDtos.DraftRequest;
import com.bigid.dto.ApiDtos.DraftResponse;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.dto.ApiDtos.SavedViewRequest;
import com.bigid.dto.ApiDtos.SavedViewResponse;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.SocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Community", description = "Follows, mute, block, drafts, saved views, and followed cities")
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

    @GetMapping("/users/me/draft")
    @Operation(summary = "Get the current user's post draft")
    public DraftResponse draft() {
        return socialService.getDraft(currentUser.require());
    }

    @PutMapping("/users/me/draft")
    @Operation(summary = "Save the current user's post draft")
    public DraftResponse saveDraft(@Valid @RequestBody DraftRequest request) {
        return socialService.saveDraft(currentUser.require(), request);
    }

    @DeleteMapping("/users/me/draft")
    @Operation(summary = "Delete the current user's post draft")
    public MessageResponse deleteDraft() {
        socialService.deleteDraft(currentUser.require());
        return new MessageResponse("Draft deleted");
    }

    @GetMapping("/users/me/views")
    @Operation(summary = "List saved searches")
    public List<SavedViewResponse> views() {
        return socialService.listViews(currentUser.require());
    }

    @PostMapping("/users/me/views")
    @Operation(summary = "Save the current search")
    public SavedViewResponse saveView(@Valid @RequestBody SavedViewRequest request) {
        return socialService.saveView(currentUser.require(), request);
    }

    @DeleteMapping("/users/me/views/{id}")
    @Operation(summary = "Delete a saved search")
    public MessageResponse deleteView(@PathVariable Long id) {
        socialService.deleteView(currentUser.require(), id);
        return new MessageResponse("Saved view deleted");
    }

    @GetMapping("/users/me/cities")
    @Operation(summary = "List followed cities")
    public List<CityFollowResponse> cities() {
        return socialService.listCities(currentUser.require());
    }

    @PostMapping("/users/me/cities")
    @Operation(summary = "Follow a city")
    public List<CityFollowResponse> followCity(@Valid @RequestBody CityFollowRequest request) {
        return socialService.followCity(currentUser.require(), request);
    }

    @DeleteMapping("/users/me/cities")
    @Operation(summary = "Unfollow a city")
    public List<CityFollowResponse> unfollowCity(@RequestParam String location, @RequestParam String country) {
        return socialService.unfollowCity(currentUser.require(), location, country);
    }
}
