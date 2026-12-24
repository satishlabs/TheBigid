package com.bigid.web;

import com.bigid.dto.ApiDtos.AiAssistRequest;
import com.bigid.dto.ApiDtos.AiAssistResponse;
import com.bigid.dto.ApiDtos.AiStatusResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.AiService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
@Tag(name = "AI", description = "Writing assist and thread summaries")
public class AiController {

    private final AiService aiService;
    private final CurrentUser currentUser;

    public AiController(AiService aiService, CurrentUser currentUser) {
        this.aiService = aiService;
        this.currentUser = currentUser;
    }

    @GetMapping("/status")
    @Operation(summary = "AI status", description = "Shows whether BIGID Assist or a configured model is active.")
    public AiStatusResponse status() {
        currentUser.require();
        return aiService.status();
    }

    @PostMapping("/assist")
    @Operation(summary = "AI assist", description = "COMPOSE improves a draft. SUMMARY condenses a post and its replies.")
    public AiAssistResponse assist(@Valid @RequestBody AiAssistRequest request) {
        return aiService.assist(currentUser.require(), request);
    }
}
