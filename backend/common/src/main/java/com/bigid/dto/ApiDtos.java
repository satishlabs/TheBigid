package com.bigid.dto;

import com.bigid.domain.PostCategory;
import com.bigid.domain.PostType;
import com.bigid.domain.VoteType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Set;

public final class ApiDtos {

    private ApiDtos() {}

    @Schema(description = "New account payload. Username, password, email, date of birth, location, and country are required.")
    public record RegisterRequest(
            @NotBlank @Size(min = 3, max = 32) @Pattern(regexp = "^[A-Za-z0-9_]+$", message = "must use letters, numbers, or underscore") String username,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank String passwordConfirm,
            @NotBlank @Email String email,
            @NotNull @Past LocalDate dateOfBirth,
            @NotBlank @Size(max = 80) String location,
            @NotBlank @Size(max = 80) String country,
            Double longitude,
            Double latitude,
            String avatarPath
    ) {}

    @Schema(description = "Login credentials")
    public record LoginRequest(@NotBlank String username, @NotBlank String password) {}

    @Schema(description = "JWT and public profile returned after register or login")
    public record AuthResponse(String token, UserResponse user) {}

    @Schema(description = "Public user profile. Password hashes are never returned.")
    public record UserResponse(
            Long id,
            String username,
            String email,
            String location,
            String country,
            Double longitude,
            Double latitude,
            String userType,
            String avatarPath,
            LocalDate dateOfBirth,
            int notificationCount,
            int pushAvailable,
            Instant createdAt,
            int followerCount,
            int followingCount,
            int postCount,
            boolean following,
            boolean muted,
            boolean blocked,
            String connectionStatus,
            int connectionCount,
            boolean emailVerified,
            boolean onboardingComplete,
            boolean nearbyAlerts,
            int nearbyRadiusKm
    ) {}

    public record ProfileUpdateRequest(
            String email,
            String location,
            String country,
            Double longitude,
            Double latitude,
            LocalDate dateOfBirth
    ) {}

    public record PasswordChangeRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 8, max = 72) String newPassword
    ) {}

    public record AvatarUpdateRequest(@NotBlank String avatarPath) {}

    @Schema(description = "Create a GENERAL, EVENT, VISUAL, QUESTION, or LINK post. Title, details, type, category, place, and coordinates are required.")
    public record CreatePostRequest(
            @NotBlank @Size(min = 3, max = 120) String title,
            @NotBlank @Size(min = 8, max = 3000) String body,
            Set<String> tags,
            @NotNull PostType type,
            @NotNull PostCategory category,
            String userInputCategory,
            @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
            @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
            @NotBlank @Size(max = 80) String location,
            @NotBlank @Size(max = 80) String country,
            String imagePath,
            boolean anonymous,
            boolean nsfw,
            String toField,
            String fromField,
            Instant eventDate
    ) {}

    @Schema(description = "Post or comment vote. Use reason when type is NSFW.")
    public record VoteRequest(@NotNull VoteType type, String reason) {}

    public record CommentRequest(@NotBlank @Size(max = 2000) String content) {}

    public record TagsRequest(Set<String> tags) {}

    public record NotificationToggleRequest(boolean enabled) {}

    public record VoteState(
            boolean upVote,
            boolean downVote,
            boolean pushed,
            boolean reportedNsfw
    ) {}

    public record ReplyResponse(
            Long id,
            Long commentId,
            String content,
            String username,
            int likeCount,
            Instant createdAt
    ) {}

    public record CommentResponse(
            Long id,
            Long postId,
            String content,
            String username,
            int likeCount,
            Instant createdAt,
            boolean accepted,
            boolean pinned,
            Instant updatedAt,
            List<ReplyResponse> replies
    ) {}

    @Schema(description = "Feed or detail view of a post, including the current user's vote and save state")
    public record PostResponse(
            Long id,
            String title,
            String body,
            Set<String> tags,
            PostType type,
            PostCategory category,
            String userInputCategory,
            Double longitude,
            Double latitude,
            String location,
            String country,
            String imagePath,
            boolean anonymous,
            boolean nsfw,
            String toField,
            String fromField,
            Instant eventDate,
            int voteCount,
            int commentsCount,
            int savedCount,
            int pushCount,
            Instant createdAt,
            Long authorId,
            String username,
            String avatarPath,
            boolean saved,
            boolean following,
            boolean notificationsEnabled,
            VoteState voteState,
            boolean hidden,
            Long acceptedCommentId,
            int rsvpCount,
            boolean rsvped,
            boolean reminder,
            int viewCount,
            Long pinnedCommentId,
            boolean poll
    ) {}

    public record PageResponse<T>(List<T> content, int page, int size, long totalElements, int totalPages) {}

    public record MapPoint(
            Long postId,
            String title,
            PostType type,
            Double latitude,
            Double longitude,
            String location,
            String country
    ) {}

    public record HeatPoint(String country, long count) {}

    public record TagCount(String tag, long count) {}

    public record PeoplePoint(
            String location,
            String country,
            Double latitude,
            Double longitude,
            long count,
            List<String> members
    ) {}

    public record NotificationResponse(
            Long id,
            String type,
            String status,
            String message,
            Long postId,
            Long actorId,
            String actorUsername,
            Instant createdAt
    ) {}

    public record UploadResponse(String path, String url) {}

    public record MessageResponse(String message) {}

    public record DraftRequest(@NotBlank String payload) {}

    public record DraftResponse(String payload, Instant updatedAt) {}

    public record SavedViewRequest(@NotBlank @Size(max = 80) String name, @NotBlank @Size(max = 500) String queryString) {}

    public record SavedViewResponse(Long id, String name, String queryString, Instant createdAt) {}

    public record CityFollowRequest(@NotBlank @Size(max = 80) String location, @NotBlank @Size(max = 80) String country) {}

    public record CityFollowResponse(String location, String country) {}

    public record RsvpRequest(boolean reminder) {}

    public record ReportItem(
            Long postId,
            String title,
            String username,
            String reason,
            Instant reportedAt,
            boolean hidden,
            boolean nsfw
    ) {}

    public record ModerationActionItem(
            Long id,
            Long postId,
            String title,
            String adminUsername,
            String action,
            String reason,
            Instant createdAt
    ) {}

    public record ConnectionRequestResponse(
            Long id,
            String username,
            String avatarPath,
            String location,
            String country,
            Instant createdAt
    ) {}

    public record ConversationResponse(
            Long id,
            String username,
            String avatarPath,
            String lastMessage,
            Instant updatedAt,
            long unreadCount
    ) {}

    public record DirectMessageResponse(
            Long id,
            Long conversationId,
            String senderUsername,
            String body,
            Instant createdAt,
            Instant readAt,
            String attachmentPath,
            Long replyToId
    ) {}

    public record OpenConversationRequest(@NotBlank String username) {}

    public record SendMessageRequest(
            @Size(max = 2000) String body,
            String attachmentPath,
            Long replyToId
    ) {}

    public record UnreadCountResponse(long unreadCount) {}

    public record AiAssistRequest(
            @NotBlank String action,
            @Size(max = 120) String title,
            @Size(max = 4000) String body,
            String type,
            Long postId
    ) {}

    public record AiAssistResponse(
            String title,
            String body,
            List<String> tags,
            String summary,
            String source
    ) {}

    public record AiStatusResponse(boolean available, String mode, String label) {}

    public record ForgotPasswordRequest(@NotBlank String usernameOrEmail) {}

    public record ResetPasswordRequest(@NotBlank String token, @NotBlank @Size(min = 8, max = 72) String newPassword) {}

    public record VerifyEmailRequest(@NotBlank String token) {}

    public record MailboxItem(String recipient, String subject, String body, String token, Instant createdAt) {}

    public record OnboardingRequest(boolean complete, Boolean nearbyAlerts) {}

    public record AlertPrefsRequest(boolean nearbyAlerts, Integer nearbyRadiusKm) {}

    public record HappeningResponse(List<PostResponse> today, List<PostResponse> weekend) {}

    public record SearchHit(String kind, Long id, String title, String subtitle, String location) {}

    public record SearchResponse(List<PostResponse> posts, List<UserResponse> people, List<SearchHit> places, List<TagCount> tags) {}

    public record PollOptionResponse(Long id, String label, int votes, boolean voted) {}

    public record PollResponse(Long postId, List<PollOptionResponse> options, int totalVotes) {}

    public record PollCreateRequest(List<@NotBlank @Size(max = 80) String> options) {}

    public record PollVoteRequest(@NotNull Long optionId) {}

    public record GoingResponse(Long postId, int count, List<UserResponse> people) {}

    public record CollectionRequest(@NotBlank @Size(max = 80) String name) {}

    public record CollectionResponse(Long id, String name, int postCount, Instant createdAt) {}

    public record CollectionItemRequest(@NotNull Long postId) {}

    public record InsightsResponse(Long postId, int views, int rsvps, int comments, int votes, int saves) {}

    public record RecapResponse(int posts, int comments, int rsvps, int newFollowers, List<PostResponse> topPosts) {}

    public record PlaceDetailsResponse(
            String location,
            String country,
            Double latitude,
            Double longitude,
            String summary,
            String directionsUrl,
            String mapsUrl,
            long memberCount,
            long postCount
    ) {}

    public record TranslateRequest(@NotBlank @Size(max = 4000) String text, @NotBlank @Size(max = 16) String target) {}

    public record TranslateResponse(String text, String translated, String target, String source) {}

    public record TypingRequest(boolean typing) {}

    public record TypingResponse(String username, boolean typing, Instant at) {}

    public record CityGroupResponse(
            String location,
            String country,
            long memberCount,
            long postCount,
            List<UserResponse> members,
            List<PostResponse> posts
    ) {}

    public record HideRequest(String reason) {}

    public record LiveEvent(String type, String message, Long postId, Instant at) {}
}
