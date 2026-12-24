package com.bigid.web;

import com.bigid.dto.ApiDtos.CommentRequest;
import com.bigid.dto.ApiDtos.CommentResponse;
import com.bigid.dto.ApiDtos.CreatePostRequest;
import com.bigid.dto.ApiDtos.MessageResponse;
import com.bigid.dto.ApiDtos.NotificationToggleRequest;
import com.bigid.dto.ApiDtos.PageResponse;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.dto.ApiDtos.ReplyResponse;
import com.bigid.dto.ApiDtos.RsvpRequest;
import com.bigid.dto.ApiDtos.TagCount;
import com.bigid.dto.ApiDtos.TagsRequest;
import com.bigid.dto.ApiDtos.VoteRequest;
import com.bigid.security.CurrentUser;
import com.bigid.service.PostService;
import com.bigid.service.SocialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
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
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "Posts", description = "Feed, posts, votes, comments, replies, saves, follows, and tags")
public class PostController {

    private final PostService postService;
    private final SocialService socialService;
    private final CurrentUser currentUser;

    public PostController(PostService postService, SocialService socialService, CurrentUser currentUser) {
        this.postService = postService;
        this.socialService = socialService;
        this.currentUser = currentUser;
    }

    @GetMapping("/tags")
    @SecurityRequirements
    @Operation(summary = "List tags used on public posts")
    public List<TagCount> tags() {
        return postService.tags();
    }

    @GetMapping("/posts")
    @SecurityRequirements
    @Operation(summary = "List the post feed", description = "Supports sort, type, category, NSFW, To/From, search, and pagination. When signed in, recent order shows the current user's posts first.")
    public PageResponse<PostResponse> feed(
            @Parameter(description = "recent, vote, discussed, saved, following, rising, quality, myposts")
            @RequestParam(defaultValue = "recent") String sort,
            @Parameter(description = "Comma-separated types: GENERAL, EVENT, VISUAL, QUESTION, LINK")
            @RequestParam(required = false) String types,
            @Parameter(description = "Comma-separated categories")
            @RequestParam(required = false) String categories,
            @RequestParam(defaultValue = "false") boolean includeNsfw,
            @RequestParam(defaultValue = "false") boolean toFromOnly,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return postService.feed(currentUser.optional(), sort, types, categories, includeNsfw, toFromOnly, q, page, size);
    }

    @PostMapping("/posts")
    @Operation(summary = "Create a post", description = "Requires title, details, type, category, location, country, latitude, and longitude. Events need a date, visuals need a photo, links need a URL, and Custom needs a category name.")
    public PostResponse create(@Valid @RequestBody CreatePostRequest request) {
        return postService.create(currentUser.require(), request);
    }

    @GetMapping("/posts/{id}")
    @SecurityRequirements
    @Operation(summary = "Get a post by id")
    public PostResponse get(@PathVariable Long id) {
        return postService.get(id, currentUser.optional());
    }

    @PutMapping("/posts/{id}")
    @Operation(summary = "Edit a post owned by the current user")
    public PostResponse update(@PathVariable Long id, @Valid @RequestBody CreatePostRequest request) {
        return postService.update(currentUser.require(), id, request);
    }

    @DeleteMapping("/posts/{id}")
    @Operation(summary = "Delete a post owned by the current user")
    public MessageResponse delete(@PathVariable Long id) {
        postService.delete(currentUser.require(), id);
        return new MessageResponse("Post deleted");
    }

    @PostMapping("/posts/{id}/rsvp")
    @Operation(summary = "RSVP to an event")
    public PostResponse rsvp(@PathVariable Long id, @RequestBody(required = false) RsvpRequest request) {
        return socialService.rsvp(currentUser.require(), id, request == null ? new RsvpRequest(true) : request);
    }

    @DeleteMapping("/posts/{id}/rsvp")
    @Operation(summary = "Cancel an event RSVP")
    public PostResponse cancelRsvp(@PathVariable Long id) {
        return socialService.cancelRsvp(currentUser.require(), id);
    }

    @GetMapping("/posts/{id}/calendar.ics")
    @SecurityRequirements
    @Operation(summary = "Download an event calendar file")
    public ResponseEntity<String> calendar(@PathVariable Long id) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"bigid-event-" + id + ".ics\"")
                .contentType(MediaType.parseMediaType("text/calendar"))
                .body(socialService.calendar(id));
    }

    @PostMapping("/posts/{id}/votes")
    @Operation(summary = "Vote on a post", description = "Vote types: UP, DOWN, PUSH, NSFW. UP and DOWN toggle.")
    public PostResponse vote(@PathVariable Long id, @Valid @RequestBody VoteRequest request) {
        return postService.vote(currentUser.require(), id, request);
    }

    @GetMapping("/posts/{id}/comments")
    @SecurityRequirements
    @Operation(summary = "List comments and replies for a post")
    public List<CommentResponse> comments(@PathVariable Long id) {
        return postService.listComments(id);
    }

    @PostMapping("/posts/{id}/comments")
    @Operation(summary = "Add a comment to a post")
    public CommentResponse addComment(@PathVariable Long id, @Valid @RequestBody CommentRequest request) {
        return postService.addComment(currentUser.require(), id, request);
    }

    @PostMapping("/comments/{id}/replies")
    @Operation(summary = "Reply to a comment")
    public ReplyResponse reply(@PathVariable Long id, @Valid @RequestBody CommentRequest request) {
        return postService.addReply(currentUser.require(), id, request);
    }

    @PostMapping("/comments/{id}/votes")
    @Operation(summary = "Vote on a comment", description = "Vote types: UP or DOWN.")
    public CommentResponse voteComment(@PathVariable Long id, @Valid @RequestBody VoteRequest request) {
        return postService.voteComment(currentUser.require(), id, request.type());
    }

    @PostMapping("/comments/{id}/accept")
    @Operation(summary = "Accept an answer on a question")
    public CommentResponse accept(@PathVariable Long id) {
        return socialService.acceptAnswer(currentUser.require(), id);
    }

    @PostMapping("/replies/{id}/votes")
    @Operation(summary = "Like a reply")
    public ReplyResponse voteReply(@PathVariable Long id) {
        return postService.voteReply(currentUser.require(), id);
    }

    @PostMapping("/posts/{id}/save")
    @Operation(summary = "Save a post")
    public PostResponse save(@PathVariable Long id) {
        return postService.save(currentUser.require(), id);
    }

    @DeleteMapping("/posts/{id}/save")
    @Operation(summary = "Unsave a post")
    public PostResponse unsave(@PathVariable Long id) {
        return postService.unsave(currentUser.require(), id);
    }

    @PostMapping("/posts/{id}/follow")
    @Operation(summary = "Follow a post")
    public PostResponse follow(@PathVariable Long id) {
        return postService.follow(currentUser.require(), id);
    }

    @PutMapping("/posts/{id}/notifications")
    @Operation(summary = "Enable or disable notifications for a followed post")
    public PostResponse notifications(@PathVariable Long id, @RequestBody NotificationToggleRequest request) {
        return postService.setNotifications(currentUser.require(), id, request.enabled());
    }

    @PutMapping("/posts/{id}/tags")
    @Operation(summary = "Replace tags on a post owned by the current user")
    public PostResponse tags(@PathVariable Long id, @RequestBody TagsRequest request) {
        return postService.updateTags(currentUser.require(), id, request.tags());
    }
}
