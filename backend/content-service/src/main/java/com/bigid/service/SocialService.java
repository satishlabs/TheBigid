package com.bigid.service;

import com.bigid.domain.Comment;
import com.bigid.domain.EventReminderSent;
import com.bigid.domain.EventRsvp;
import com.bigid.domain.FollowedCity;
import com.bigid.domain.ModerationAction;
import com.bigid.domain.Post;
import com.bigid.domain.PostDraft;
import com.bigid.domain.PostType;
import com.bigid.domain.SavedView;
import com.bigid.domain.UserAccount;
import com.bigid.domain.UserFollow;
import com.bigid.domain.UserRelation;
import com.bigid.dto.ApiDtos.CityFollowRequest;
import com.bigid.dto.ApiDtos.CityFollowResponse;
import com.bigid.dto.ApiDtos.CommentResponse;
import com.bigid.dto.ApiDtos.DraftRequest;
import com.bigid.dto.ApiDtos.DraftResponse;
import com.bigid.dto.ApiDtos.ModerationActionItem;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.dto.ApiDtos.ReportItem;
import com.bigid.dto.ApiDtos.RsvpRequest;
import com.bigid.dto.ApiDtos.SavedViewRequest;
import com.bigid.dto.ApiDtos.SavedViewResponse;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.exception.ApiException;
import com.bigid.repo.CommentRepository;
import com.bigid.repo.EventReminderSentRepository;
import com.bigid.repo.EventRsvpRepository;
import com.bigid.repo.FollowedCityRepository;
import com.bigid.repo.ModerationActionRepository;
import com.bigid.repo.PostDraftRepository;
import com.bigid.repo.PostRepository;
import com.bigid.repo.PostVoteRepository;
import com.bigid.repo.SavedViewRepository;
import com.bigid.domain.UserConnection;
import com.bigid.repo.UserAccountRepository;
import com.bigid.repo.UserConnectionRepository;
import com.bigid.repo.UserFollowRepository;
import com.bigid.repo.UserRelationRepository;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SocialService {

    private static final Pattern MENTION = Pattern.compile("@([A-Za-z0-9_]{3,32})");
    private static final DateTimeFormatter ICS = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'").withZone(ZoneOffset.UTC);

    private final UserAccountRepository users;
    private final UserFollowRepository follows;
    private final UserRelationRepository relations;
    private final UserConnectionRepository connections;
    private final EventRsvpRepository rsvps;
    private final EventReminderSentRepository remindersSent;
    private final PostDraftRepository drafts;
    private final SavedViewRepository views;
    private final FollowedCityRepository cities;
    private final PostRepository posts;
    private final CommentRepository comments;
    private final PostVoteRepository postVotes;
    private final ModerationActionRepository moderationActions;
    private final NotificationService notifications;
    private final PostService postService;

    public SocialService(
            UserAccountRepository users,
            UserFollowRepository follows,
            UserRelationRepository relations,
            UserConnectionRepository connections,
            EventRsvpRepository rsvps,
            EventReminderSentRepository remindersSent,
            PostDraftRepository drafts,
            SavedViewRepository views,
            FollowedCityRepository cities,
            PostRepository posts,
            CommentRepository comments,
            PostVoteRepository postVotes,
            ModerationActionRepository moderationActions,
            NotificationService notifications,
            @org.springframework.context.annotation.Lazy PostService postService) {
        this.users = users;
        this.follows = follows;
        this.relations = relations;
        this.connections = connections;
        this.rsvps = rsvps;
        this.remindersSent = remindersSent;
        this.drafts = drafts;
        this.views = views;
        this.cities = cities;
        this.posts = posts;
        this.comments = comments;
        this.postVotes = postVotes;
        this.moderationActions = moderationActions;
        this.notifications = notifications;
        this.postService = postService;
    }

    public UserResponse profile(String username, UserAccount viewer) {
        UserAccount user = requireUser(username);
        String relation = viewer == null ? null : relations.findByActorIdAndTargetId(viewer.getId(), user.getId()).map(UserRelation::getKind).orElse(null);
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                viewer != null && viewer.getId().equals(user.getId()) ? user.getEmail() : null,
                user.getLocation(),
                user.getCountry(),
                user.getLongitude(),
                user.getLatitude(),
                user.getUserType(),
                user.getAvatarPath(),
                user.getDateOfBirth(),
                viewer != null && viewer.getId().equals(user.getId()) ? user.getNotificationCount() : 0,
                viewer != null && viewer.getId().equals(user.getId()) ? user.getPushAvailable() : 0,
                user.getCreatedAt(),
                (int) follows.countByFollowingId(user.getId()),
                (int) follows.countByFollowerId(user.getId()),
                (int) posts.countByCreatedById(user.getId()),
                viewer != null && follows.existsByFollowerIdAndFollowingId(viewer.getId(), user.getId()),
                "MUTE".equals(relation),
                "BLOCK".equals(relation),
                connectionStatus(viewer, user),
                (int) connections.countAcceptedFor(user.getId()),
                user.isEmailVerified(),
                user.isOnboardingComplete(),
                user.isNearbyAlerts(),
                user.getNearbyRadiusKm());
    }

    public List<UserResponse> followers(String username, UserAccount viewer) {
        UserAccount user = requireUser(username);
        return follows.findByFollowingId(user.getId()).stream()
                .map(follow -> users.findById(follow.getFollowerId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .map(member -> profile(member.getUsername(), viewer))
                .toList();
    }

    public List<UserResponse> following(String username, UserAccount viewer) {
        UserAccount user = requireUser(username);
        return follows.findByFollowerId(user.getId()).stream()
                .map(follow -> users.findById(follow.getFollowingId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .map(member -> profile(member.getUsername(), viewer))
                .toList();
    }

    private String connectionStatus(UserAccount viewer, UserAccount user) {
        if (viewer == null || viewer.getId().equals(user.getId())) {
            return "NONE";
        }
        return connections.findBetween(viewer.getId(), user.getId())
                .map(connection -> statusFor(connection, viewer.getId()))
                .orElse("NONE");
    }

    private String statusFor(UserConnection connection, Long viewerId) {
        if ("ACCEPTED".equals(connection.getStatus())) {
            return "CONNECTED";
        }
        if (!"PENDING".equals(connection.getStatus())) {
            return "NONE";
        }
        return viewerId.equals(connection.getRequesterId()) ? "PENDING_OUT" : "PENDING_IN";
    }

    @Transactional
    public UserResponse followUser(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        if (actor.getId().equals(target.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot follow yourself");
        }
        if (isBlockedEitherWay(actor.getId(), target.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You cannot follow this member");
        }
        if (!follows.existsByFollowerIdAndFollowingId(actor.getId(), target.getId())) {
            UserFollow follow = new UserFollow();
            follow.setFollowerId(actor.getId());
            follow.setFollowingId(target.getId());
            follows.save(follow);
            notifications.notify(target.getId(), actor.getId(), null, "FOLLOWING", actor.getUsername() + " started following you");
        }
        return profile(username, actor);
    }

    @Transactional
    public UserResponse unfollowUser(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        follows.deleteByFollowerIdAndFollowingId(actor.getId(), target.getId());
        return profile(username, actor);
    }

    @Transactional
    public UserResponse setRelation(UserAccount actor, String username, String kind) {
        UserAccount target = requireUser(username);
        if (actor.getId().equals(target.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot mute or block yourself");
        }
        UserRelation relation = relations.findByActorIdAndTargetId(actor.getId(), target.getId()).orElseGet(UserRelation::new);
        relation.setActorId(actor.getId());
        relation.setTargetId(target.getId());
        relation.setKind(kind);
        relations.save(relation);
        if ("BLOCK".equals(kind)) {
            follows.deleteByFollowerIdAndFollowingId(actor.getId(), target.getId());
            follows.deleteByFollowerIdAndFollowingId(target.getId(), actor.getId());
            connections.findBetween(actor.getId(), target.getId()).ifPresent(connections::delete);
        }
        return profile(username, actor);
    }

    @Transactional
    public UserResponse clearRelation(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        relations.deleteByActorIdAndTargetId(actor.getId(), target.getId());
        return profile(username, actor);
    }

    public Set<Long> hiddenAuthorIds(UserAccount viewer) {
        Set<Long> hidden = new HashSet<>();
        if (viewer == null) {
            return hidden;
        }
        for (UserRelation relation : relations.findByActorId(viewer.getId())) {
            hidden.add(relation.getTargetId());
        }
        for (UserRelation relation : relations.findByTargetId(viewer.getId())) {
            if ("BLOCK".equals(relation.getKind())) {
                hidden.add(relation.getActorId());
            }
        }
        return hidden;
    }

    public boolean canSee(Post post, UserAccount viewer) {
        boolean ownerOrAdmin = viewer != null && (viewer.getId().equals(post.getCreatedBy().getId()) || isAdmin(viewer));
        if (post.isHidden() || post.isPrivatePost()) {
            return ownerOrAdmin;
        }
        if (viewer == null) {
            return true;
        }
        return !hiddenAuthorIds(viewer).contains(post.getCreatedBy().getId())
                || viewer.getId().equals(post.getCreatedBy().getId());
    }

    public List<Long> followedPeopleIds(UserAccount viewer) {
        if (viewer == null) {
            return List.of();
        }
        return follows.findByFollowerId(viewer.getId()).stream().map(UserFollow::getFollowingId).toList();
    }

    @Transactional
    public PostResponse rsvp(UserAccount user, Long postId, RsvpRequest request) {
        Post post = requireVisiblePost(postId, user);
        if (post.getType() != PostType.EVENT) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "RSVP is only available for events");
        }
        EventRsvp rsvp = rsvps.findByUserIdAndPostId(user.getId(), postId).orElseGet(EventRsvp::new);
        rsvp.setUserId(user.getId());
        rsvp.setPostId(postId);
        rsvp.setReminder(request == null || request.reminder());
        rsvps.save(rsvp);
        notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "RSVP", user.getUsername() + " is going to your event");
        return postService.get(postId, user);
    }

    @Transactional
    public PostResponse cancelRsvp(UserAccount user, Long postId) {
        requireVisiblePost(postId, user);
        rsvps.deleteByUserIdAndPostId(user.getId(), postId);
        return postService.get(postId, user);
    }

    public String calendar(Long postId) {
        Post post = posts.findById(postId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
        if (!canSee(post, null)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Post not found");
        }
        if (post.getType() != PostType.EVENT || post.getEventDate() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "This post is not a dated event");
        }
        Instant start = post.getEventDate();
        Instant end = start.plus(2, ChronoUnit.HOURS);
        String location = String.join(", ", List.of(
                post.getLocation() == null ? "" : post.getLocation(),
                post.getCountry() == null ? "" : post.getCountry()).stream().filter(value -> !value.isBlank()).toList());
        return """
                BEGIN:VCALENDAR
                VERSION:2.0
                PRODID:-//BIGID//EN
                CALSCALE:GREGORIAN
                BEGIN:VEVENT
                UID:bigid-%d@bigid
                DTSTAMP:%s
                DTSTART:%s
                DTEND:%s
                SUMMARY:%s
                DESCRIPTION:%s
                LOCATION:%s
                END:VEVENT
                END:VCALENDAR
                """.formatted(
                post.getId(),
                ICS.format(Instant.now()),
                ICS.format(start),
                ICS.format(end),
                escapeIcs(post.getTitle()),
                escapeIcs(post.getBody()),
                escapeIcs(location));
    }

    @Transactional
    public CommentResponse acceptAnswer(UserAccount user, Long commentId) {
        Comment comment = comments.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
        Post post = requireVisiblePost(comment.getPostId(), user);
        if (post.getType() != PostType.QUESTION) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Only questions can accept an answer");
        }
        if (!post.getCreatedBy().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the question author can accept an answer");
        }
        comments.findByPostIdOrderByCreatedAtAsc(post.getId()).forEach(item -> item.setAccepted(item.getId().equals(commentId)));
        comment.setAccepted(true);
        post.setAcceptedCommentId(commentId);
        post.setUpdatedAt(Instant.now());
        notifications.notify(comment.getUser().getId(), user.getId(), post.getId(), "ACCEPTED", user.getUsername() + " accepted your answer");
        return postService.commentView(comment);
    }

    public void notifyMentions(UserAccount actor, Long postId, String content) {
        if (content == null) {
            return;
        }
        Matcher matcher = MENTION.matcher(content);
        Set<String> seen = new HashSet<>();
        while (matcher.find()) {
            String username = matcher.group(1);
            if (!seen.add(username.toLowerCase(Locale.ROOT))) {
                continue;
            }
            users.findByUsername(username).ifPresent(target ->
                    notifications.notify(target.getId(), actor.getId(), postId, "MENTION", actor.getUsername() + " mentioned you"));
        }
    }

    public DraftResponse getDraft(UserAccount user) {
        return drafts.findById(user.getId())
                .map(draft -> new DraftResponse(draft.getPayload(), draft.getUpdatedAt()))
                .orElse(new DraftResponse("{}", Instant.now()));
    }

    @Transactional
    public DraftResponse saveDraft(UserAccount user, DraftRequest request) {
        PostDraft draft = drafts.findById(user.getId()).orElseGet(PostDraft::new);
        draft.setUserId(user.getId());
        draft.setPayload(request.payload());
        draft.setUpdatedAt(Instant.now());
        drafts.save(draft);
        return new DraftResponse(draft.getPayload(), draft.getUpdatedAt());
    }

    @Transactional
    public void deleteDraft(UserAccount user) {
        drafts.deleteById(user.getId());
    }

    public List<SavedViewResponse> listViews(UserAccount user) {
        return views.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(view -> new SavedViewResponse(view.getId(), view.getName(), view.getQueryString(), view.getCreatedAt()))
                .toList();
    }

    @Transactional
    public SavedViewResponse saveView(UserAccount user, SavedViewRequest request) {
        SavedView view = new SavedView();
        view.setUserId(user.getId());
        view.setName(request.name().trim());
        view.setQueryString(request.queryString().trim());
        views.save(view);
        return new SavedViewResponse(view.getId(), view.getName(), view.getQueryString(), view.getCreatedAt());
    }

    @Transactional
    public void deleteView(UserAccount user, Long id) {
        SavedView view = views.findByIdAndUserId(id, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Saved view not found"));
        views.delete(view);
    }

    public List<CityFollowResponse> listCities(UserAccount user) {
        return cities.findByUserIdOrderByLocationAsc(user.getId()).stream()
                .map(city -> new CityFollowResponse(city.getLocation(), city.getCountry()))
                .toList();
    }

    @Transactional
    public List<CityFollowResponse> followCity(UserAccount user, CityFollowRequest request) {
        if (!cities.existsByUserIdAndLocationIgnoreCaseAndCountryIgnoreCase(user.getId(), request.location(), request.country())) {
            FollowedCity city = new FollowedCity();
            city.setUserId(user.getId());
            city.setLocation(request.location().trim());
            city.setCountry(request.country().trim());
            cities.save(city);
        }
        return listCities(user);
    }

    @Transactional
    public List<CityFollowResponse> unfollowCity(UserAccount user, String location, String country) {
        cities.deleteByUserIdAndLocationIgnoreCaseAndCountryIgnoreCase(user.getId(), location, country);
        return listCities(user);
    }

    @Transactional(readOnly = true)
    public List<ReportItem> reports(UserAccount admin) {
        requireAdmin(admin);
        return postVotes.findByReportedNsfwTrueOrderByUpdatedAtDesc().stream()
                .map(vote -> {
                    Post post = posts.findById(vote.getPostId()).orElse(null);
                    if (post == null) {
                        return null;
                    }
                    return new ReportItem(
                            post.getId(),
                            post.getTitle(),
                            post.getCreatedBy().getUsername(),
                            vote.getNsfwReason(),
                            vote.getUpdatedAt(),
                            post.isHidden(),
                            post.isNsfw());
                })
                .filter(item -> item != null)
                .toList();
    }

    @Transactional
    public PostResponse setHidden(UserAccount admin, Long postId, boolean hidden) {
        requireAdmin(admin);
        Post post = posts.findById(postId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
        post.setHidden(hidden);
        post.setUpdatedAt(Instant.now());
        ModerationAction action = new ModerationAction();
        action.setPostId(postId);
        action.setAdminId(admin.getId());
        action.setAction(hidden ? "HIDE" : "UNHIDE");
        action.setReason(hidden ? "Hidden from the public feed" : "Restored to the public feed");
        moderationActions.save(action);
        notifications.notify(post.getCreatedBy().getId(), admin.getId(), postId, "MODERATION",
                hidden ? "A moderator hid your ID" : "A moderator restored your ID");
        return postService.get(postId, admin);
    }

    @Transactional(readOnly = true)
    public List<ModerationActionItem> moderationHistory(UserAccount admin) {
        requireAdmin(admin);
        return moderationActions.findTop50ByOrderByCreatedAtDesc().stream()
                .map(action -> {
                    Post post = posts.findById(action.getPostId()).orElse(null);
                    UserAccount actor = users.findById(action.getAdminId()).orElse(null);
                    return new ModerationActionItem(
                            action.getId(),
                            action.getPostId(),
                            post == null ? "Post " + action.getPostId() : post.getTitle(),
                            actor == null ? "admin" : actor.getUsername(),
                            action.getAction(),
                            action.getReason(),
                            action.getCreatedAt());
                })
                .toList();
    }

    @Scheduled(fixedDelay = 300000)
    @Transactional
    public void sendEventReminders() {
        Instant now = Instant.now();
        Instant soon = now.plus(60, ChronoUnit.MINUTES);
        for (Post post : posts.findByEventDateBetween(now, soon)) {
            if (post.getType() != PostType.EVENT || post.isHidden()) {
                continue;
            }
            for (EventRsvp rsvp : rsvps.findByPostId(post.getId())) {
                if (!rsvp.isReminder() || remindersSent.existsByUserIdAndPostId(rsvp.getUserId(), post.getId())) {
                    continue;
                }
                notifications.notify(rsvp.getUserId(), post.getCreatedBy().getId(), post.getId(), "EVENT_REMINDER",
                        "Reminder: " + post.getTitle() + " starts soon");
                EventReminderSent sent = new EventReminderSent();
                sent.setUserId(rsvp.getUserId());
                sent.setPostId(post.getId());
                remindersSent.save(sent);
            }
        }
    }

    public boolean isAdmin(UserAccount user) {
        return user != null && "ADMIN".equalsIgnoreCase(user.getUserType());
    }

    private boolean isBlockedEitherWay(Long left, Long right) {
        return relations.findByActorIdAndTargetId(left, right).map(UserRelation::getKind).filter("BLOCK"::equals).isPresent()
                || relations.findByActorIdAndTargetId(right, left).map(UserRelation::getKind).filter("BLOCK"::equals).isPresent();
    }

    private UserAccount requireUser(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private Post requireVisiblePost(Long id, UserAccount viewer) {
        Post post = posts.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
        if (!canSee(post, viewer)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Post not found");
        }
        return post;
    }

    private void requireAdmin(UserAccount user) {
        if (!isAdmin(user)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Admin access required");
        }
    }

    private String escapeIcs(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n");
    }
}
