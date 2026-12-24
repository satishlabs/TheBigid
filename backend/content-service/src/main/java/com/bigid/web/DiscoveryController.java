package com.bigid.web;

import com.bigid.dto.ApiDtos.CityGroupResponse;
import com.bigid.dto.ApiDtos.CommentRequest;
import com.bigid.dto.ApiDtos.CommentResponse;
import com.bigid.dto.ApiDtos.GoingResponse;
import com.bigid.dto.ApiDtos.HappeningResponse;
import com.bigid.dto.ApiDtos.InsightsResponse;
import com.bigid.dto.ApiDtos.PlaceDetailsResponse;
import com.bigid.dto.ApiDtos.PollCreateRequest;
import com.bigid.dto.ApiDtos.PollResponse;
import com.bigid.dto.ApiDtos.PollVoteRequest;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.dto.ApiDtos.RecapResponse;
import com.bigid.dto.ApiDtos.SearchResponse;
import com.bigid.dto.ApiDtos.TranslateRequest;
import com.bigid.dto.ApiDtos.TranslateResponse;
import com.bigid.security.CurrentUser;
import com.bigid.service.DiscoveryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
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
@Tag(name = "Discovery", description = "Happening events, search, polls, city groups, places, and translation")
public class DiscoveryController {

    private final DiscoveryService discovery;
    private final CurrentUser currentUser;

    public DiscoveryController(DiscoveryService discovery, CurrentUser currentUser) {
        this.discovery = discovery;
        this.currentUser = currentUser;
    }

    @GetMapping("/events/happening")
    @SecurityRequirements
    @Operation(summary = "List events happening today and this weekend")
    public HappeningResponse happening(
            @RequestParam(required = false) String location,
            @RequestParam(required = false) String country) {
        return discovery.happening(currentUser.optional(), location, country);
    }

    @GetMapping("/search")
    @SecurityRequirements
    @Operation(summary = "Search posts, people, places, and tags")
    public SearchResponse search(
            @RequestParam(required = false) String q,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String location) {
        return discovery.search(currentUser.optional(), q, type, location);
    }

    @GetMapping("/cities/{location}")
    @SecurityRequirements
    @Operation(summary = "Open a city group")
    public CityGroupResponse city(@PathVariable String location, @RequestParam(required = false) String country) {
        return discovery.city(currentUser.optional(), location, country);
    }

    @GetMapping("/places")
    @SecurityRequirements
    @Operation(summary = "Get place details and directions")
    public PlaceDetailsResponse place(@RequestParam String location, @RequestParam(required = false) String country) {
        return discovery.place(location, country);
    }

    @PostMapping("/posts/{id}/poll")
    @Operation(summary = "Create or replace a poll on a post")
    public PollResponse createPoll(@PathVariable Long id, @RequestBody PollCreateRequest request) {
        return discovery.createPoll(currentUser.require(), id, request);
    }

    @GetMapping("/posts/{id}/poll")
    @SecurityRequirements
    @Operation(summary = "Get poll results")
    public PollResponse poll(@PathVariable Long id) {
        return discovery.poll(currentUser.optional(), id);
    }

    @PostMapping("/posts/{id}/poll/vote")
    @Operation(summary = "Vote on a poll")
    public PollResponse vote(@PathVariable Long id, @Valid @RequestBody PollVoteRequest request) {
        return discovery.vote(currentUser.require(), id, request.optionId());
    }

    @GetMapping("/posts/{id}/going")
    @SecurityRequirements
    @Operation(summary = "List people going to an event")
    public GoingResponse going(@PathVariable Long id) {
        return discovery.going(currentUser.optional(), id);
    }

    @PutMapping("/comments/{id}")
    @Operation(summary = "Edit a comment")
    public CommentResponse editComment(@PathVariable Long id, @Valid @RequestBody CommentRequest request) {
        return discovery.editComment(currentUser.require(), id, request);
    }

    @PostMapping("/posts/{id}/pin/{commentId}")
    @Operation(summary = "Pin a comment on a post")
    public CommentResponse pin(@PathVariable Long id, @PathVariable Long commentId) {
        return discovery.pinComment(currentUser.require(), id, commentId);
    }

    @PostMapping("/posts/{id}/view")
    @SecurityRequirements
    @Operation(summary = "Record a post view")
    public PostResponse view(@PathVariable Long id) {
        return discovery.view(currentUser.optional(), id);
    }

    @GetMapping("/posts/{id}/insights")
    @Operation(summary = "Author insights for a post")
    public InsightsResponse insights(@PathVariable Long id) {
        return discovery.insights(currentUser.require(), id);
    }

    @GetMapping("/users/me/recap")
    @Operation(summary = "Weekly recap for the current user")
    public RecapResponse recap() {
        return discovery.recap(currentUser.require());
    }

    @PostMapping("/translate")
    @SecurityRequirements
    @Operation(summary = "Translate text with BIGID language help")
    public TranslateResponse translate(@Valid @RequestBody TranslateRequest request) {
        return discovery.translate(request.text(), request.target());
    }
}
