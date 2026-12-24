package com.bigid.web;

import com.bigid.dto.ApiDtos.ModerationActionItem;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.dto.ApiDtos.ReportItem;
import com.bigid.security.CurrentUser;
import com.bigid.service.SocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/admin")
@Tag(name = "Admin", description = "Report queue and post moderation")
public class AdminController {

    private final SocialService socialService;
    private final CurrentUser currentUser;

    public AdminController(SocialService socialService, CurrentUser currentUser) {
        this.socialService = socialService;
        this.currentUser = currentUser;
    }

    @GetMapping("/reports")
    @Operation(summary = "List reported posts")
    public List<ReportItem> reports() {
        return socialService.reports(currentUser.require());
    }

    @GetMapping("/actions")
    @Operation(summary = "List recent moderation actions")
    public List<ModerationActionItem> actions() {
        return socialService.moderationHistory(currentUser.require());
    }

    @PostMapping("/posts/{id}/hide")
    @Operation(summary = "Hide a reported post")
    public PostResponse hide(@PathVariable Long id) {
        return socialService.setHidden(currentUser.require(), id, true);
    }

    @PostMapping("/posts/{id}/unhide")
    @Operation(summary = "Restore a hidden post")
    public PostResponse unhide(@PathVariable Long id) {
        return socialService.setHidden(currentUser.require(), id, false);
    }
}
