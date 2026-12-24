package com.bigid.web;

import com.bigid.security.CurrentUser;
import com.bigid.service.LiveUpdateService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Live", description = "Server-sent live updates")
public class LiveController {

    private final LiveUpdateService live;
    private final CurrentUser currentUser;

    public LiveController(LiveUpdateService live, CurrentUser currentUser) {
        this.live = live;
        this.currentUser = currentUser;
    }

    @GetMapping(path = "/live", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    @Operation(summary = "Subscribe to live updates")
    public SseEmitter live() {
        currentUser.require();
        return live.subscribe();
    }
}
