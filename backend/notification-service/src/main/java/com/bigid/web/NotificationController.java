package com.bigid.web;

import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.dto.ApiDtos.NotificationResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
@Tag(name = "Notifications", description = "Activity notifications for the current user")
public class NotificationController {

    private final NotificationService notificationService;
    private final CurrentUser currentUser;

    public NotificationController(NotificationService notificationService, CurrentUser currentUser) {
        this.notificationService = notificationService;
        this.currentUser = currentUser;
    }

    @GetMapping
    @Operation(summary = "List notifications")
    public List<NotificationResponse> list() {
        return notificationService.list(currentUser.require());
    }

    @PutMapping("/{id}/read")
    @Operation(summary = "Mark one notification as read")
    public NotificationResponse read(@PathVariable Long id) {
        return notificationService.markRead(currentUser.require(), id);
    }

    @PutMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public MessageResponse readAll() {
        notificationService.markAllViewed(currentUser.require());
        return new MessageResponse("Notifications marked as read");
    }
}
