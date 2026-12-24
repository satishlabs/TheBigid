package com.bigid.service;

import com.bigid.domain.Comment;
import com.bigid.domain.PollOption;
import com.bigid.domain.PollVote;
import com.bigid.domain.Post;
import com.bigid.domain.PostType;
import com.bigid.domain.UserAccount;
import com.bigid.dto.ApiDtos.CityGroupResponse;
import com.bigid.dto.ApiDtos.CommentRequest;
import com.bigid.dto.ApiDtos.CommentResponse;
import com.bigid.dto.ApiDtos.GoingResponse;
import com.bigid.dto.ApiDtos.HappeningResponse;
import com.bigid.dto.ApiDtos.InsightsResponse;
import com.bigid.dto.ApiDtos.PlaceDetailsResponse;
import com.bigid.dto.ApiDtos.PollCreateRequest;
import com.bigid.dto.ApiDtos.PollOptionResponse;
import com.bigid.dto.ApiDtos.PollResponse;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.dto.ApiDtos.RecapResponse;
import com.bigid.dto.ApiDtos.SearchHit;
import com.bigid.dto.ApiDtos.SearchResponse;
import com.bigid.dto.ApiDtos.TagCount;
import com.bigid.dto.ApiDtos.TranslateResponse;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import com.bigid.exception.ApiException;
import com.bigid.repo.CommentRepository;
import com.bigid.repo.EventRsvpRepository;
import com.bigid.repo.PollOptionRepository;
import com.bigid.repo.PollVoteRepository;
import com.bigid.repo.PostRepository;
import com.bigid.repo.SavedPostRepository;
import com.bigid.repo.UserAccountRepository;
import com.bigid.repo.UserFollowRepository;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DiscoveryService {

    private static final Map<String, String> WORDS = Map.ofEntries(
            Map.entry("hello", "नमस्ते"),
            Map.entry("thanks", "धन्यवाद"),
            Map.entry("event", "कार्यक्रम"),
            Map.entry("market", "बाज़ार"),
            Map.entry("coffee", "कॉफ़ी"),
            Map.entry("park", "पार्क"),
            Map.entry("today", "आज"),
            Map.entry("weekend", "सप्ताहांत")
    );

    private final PostRepository posts;
    private final PostService postService;
    private final SocialService social;
    private final UserAccountRepository users;
    private final ProfileService profiles;
    private final PollOptionRepository pollOptions;
    private final PollVoteRepository pollVotes;
    private final EventRsvpRepository rsvps;
    private final CommentRepository comments;
    private final SavedPostRepository savedPosts;
    private final UserFollowRepository follows;
    private final EventPublisher events;

    public DiscoveryService(
            PostRepository posts,
            PostService postService,
            SocialService social,
            UserAccountRepository users,
            ProfileService profiles,
            PollOptionRepository pollOptions,
            PollVoteRepository pollVotes,
            EventRsvpRepository rsvps,
            CommentRepository comments,
            SavedPostRepository savedPosts,
            UserFollowRepository follows,
            EventPublisher events) {
        this.posts = posts;
        this.postService = postService;
        this.social = social;
        this.users = users;
        this.profiles = profiles;
        this.pollOptions = pollOptions;
        this.pollVotes = pollVotes;
        this.rsvps = rsvps;
        this.comments = comments;
        this.savedPosts = savedPosts;
        this.follows = follows;
        this.events = events;
    }

    @Transactional(readOnly = true)
    public HappeningResponse happening(UserAccount viewer, String location, String country) {
        Instant now = Instant.now();
        Instant endOfToday = LocalDate.now(ZoneOffset.UTC).plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        Instant weekendStart = today.with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY)).atStartOfDay().toInstant(ZoneOffset.UTC);
        if (today.getDayOfWeek() == DayOfWeek.SUNDAY) {
            weekendStart = today.atStartOfDay().toInstant(ZoneOffset.UTC);
        }
        Instant weekendEnd = weekendStart.plus(2, ChronoUnit.DAYS);
        List<PostResponse> todayEvents = eventsBetween(viewer, now.minus(2, ChronoUnit.HOURS), endOfToday, location, country);
        List<PostResponse> weekendEvents = eventsBetween(viewer, weekendStart, weekendEnd, location, country);
        return new HappeningResponse(todayEvents, weekendEvents);
    }

    @Transactional(readOnly = true)
    public SearchResponse search(UserAccount viewer, String q, String type, String location) {
        String query = q == null ? "" : q.trim();
        List<PostResponse> matchedPosts = posts.search(
                        List.of(PostType.GENERAL),
                        true,
                        List.of(),
                        true,
                        false,
                        false,
                        query,
                        Pageable.unpaged())
                .stream()
                .filter(post -> social.canSee(post, viewer))
                .filter(post -> type == null || type.isBlank() || post.getType().name().equalsIgnoreCase(type))
                .filter(post -> location == null || location.isBlank() || (post.getLocation() != null && post.getLocation().equalsIgnoreCase(location)))
                .limit(20)
                .map(post -> postService.get(post.getId(), viewer))
                .toList();
        List<UserResponse> people = users.findAll().stream()
                .filter(user -> query.isBlank()
                        || user.getUsername().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))
                        || (user.getLocation() != null && user.getLocation().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT))))
                .limit(8)
                .map(user -> profiles.profile(user, viewer))
                .toList();
        List<SearchHit> places = users.findLocatedUsers().stream()
                .filter(user -> query.isBlank() || user.getLocation().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                .map(user -> new SearchHit("PLACE", null, user.getLocation(), user.getCountry(), user.getLocation()))
                .distinct()
                .limit(8)
                .toList();
        List<TagCount> tags = postService.tags().stream()
                .filter(tag -> query.isBlank() || tag.tag().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT)))
                .limit(8)
                .toList();
        return new SearchResponse(matchedPosts, people, places, tags);
    }

    @Transactional
    public PollResponse createPoll(UserAccount user, Long postId, PollCreateRequest request) {
        Post post = requireOwned(user, postId);
        if (request.options() == null || request.options().size() < 2) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Add at least two poll options");
        }
        pollOptions.findByPostIdOrderByIdAsc(postId).forEach(pollOptions::delete);
        for (String label : request.options()) {
            if (label == null || label.isBlank()) {
                continue;
            }
            PollOption option = new PollOption();
            option.setPostId(post.getId());
            option.setLabel(label.trim());
            pollOptions.save(option);
        }
        events.publish(EventPublisher.POSTS, DomainEvent.of("POLL_CREATED", user.getId(), post.getCreatedBy().getId(), postId, post.getTitle()));
        return poll(user, postId);
    }

    @Transactional(readOnly = true)
    public PollResponse poll(UserAccount viewer, Long postId) {
        List<PollOption> options = pollOptions.findByPostIdOrderByIdAsc(postId);
        Long voted = viewer == null ? null : pollVotes.findByUserIdAndPostId(viewer.getId(), postId).map(PollVote::getOptionId).orElse(null);
        List<PollOptionResponse> mapped = options.stream()
                .map(option -> new PollOptionResponse(option.getId(), option.getLabel(), option.getVotes(), option.getId().equals(voted)))
                .toList();
        return new PollResponse(postId, mapped, (int) pollVotes.countByPostId(postId));
    }

    @Transactional
    public PollResponse vote(UserAccount user, Long postId, Long optionId) {
        PollOption option = pollOptions.findById(optionId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Poll option not found"));
        if (!option.getPostId().equals(postId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Option does not belong to this post");
        }
        PollVote existing = pollVotes.findByUserIdAndPostId(user.getId(), postId).orElse(null);
        if (existing != null) {
            pollOptions.findById(existing.getOptionId()).ifPresent(previous -> previous.setVotes(Math.max(0, previous.getVotes() - 1)));
            existing.setOptionId(optionId);
        } else {
            PollVote vote = new PollVote();
            vote.setUserId(user.getId());
            vote.setPostId(postId);
            vote.setOptionId(optionId);
            pollVotes.save(vote);
        }
        option.setVotes(option.getVotes() + 1);
        events.publish(EventPublisher.POSTS, DomainEvent.of("POLL_VOTE", user.getId(), null, postId, option.getLabel()));
        return poll(user, postId);
    }

    @Transactional(readOnly = true)
    public GoingResponse going(UserAccount viewer, Long postId) {
        List<UserResponse> people = rsvps.findByPostId(postId).stream()
                .map(rsvp -> users.findById(rsvp.getUserId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .map(user -> profiles.profile(user, viewer))
                .toList();
        return new GoingResponse(postId, people.size(), people);
    }

    @Transactional
    public CommentResponse editComment(UserAccount user, Long commentId, CommentRequest request) {
        Comment comment = comments.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
        if (!comment.getUser().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the author can edit this comment");
        }
        comment.setContent(request.content());
        comment.setUpdatedAt(Instant.now());
        return postService.commentView(comment);
    }

    @Transactional
    public CommentResponse pinComment(UserAccount user, Long postId, Long commentId) {
        Post post = requireOwned(user, postId);
        Comment comment = comments.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
        if (!comment.getPostId().equals(postId)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Comment does not belong to this post");
        }
        comments.findByPostIdOrderByCreatedAtAsc(postId).forEach(item -> item.setPinned(item.getId().equals(commentId)));
        post.setPinnedCommentId(commentId);
        return postService.commentView(comment);
    }

    @Transactional
    public PostResponse view(UserAccount viewer, Long postId) {
        Post post = posts.findById(postId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
        if (!social.canSee(post, viewer)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Post not found");
        }
        post.setViewCount(post.getViewCount() + 1);
        return postService.get(postId, viewer);
    }

    @Transactional(readOnly = true)
    public InsightsResponse insights(UserAccount user, Long postId) {
        Post post = requireOwned(user, postId);
        return new InsightsResponse(
                post.getId(),
                post.getViewCount(),
                (int) rsvps.countByPostId(postId),
                post.getCommentsCount(),
                post.getVoteCount(),
                post.getSavedCount());
    }

    @Transactional(readOnly = true)
    public RecapResponse recap(UserAccount user) {
        Instant weekAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        List<Post> mine = posts.findByCreatedById(user.getId(), Pageable.unpaged()).getContent();
        List<PostResponse> top = mine.stream()
                .sorted(Comparator.comparingInt(Post::getVoteCount).reversed())
                .limit(5)
                .map(post -> postService.get(post.getId(), user))
                .toList();
        int commentsCount = (int) mine.stream().mapToInt(Post::getCommentsCount).sum();
        int rsvpCount = mine.stream().mapToInt(post -> (int) rsvps.countByPostId(post.getId())).sum();
        int newFollowers = (int) follows.findByFollowingId(user.getId()).size();
        int recentPosts = (int) mine.stream().filter(post -> post.getCreatedAt().isAfter(weekAgo)).count();
        return new RecapResponse(recentPosts, commentsCount, rsvpCount, newFollowers, top);
    }

    @Transactional(readOnly = true)
    public CityGroupResponse city(UserAccount viewer, String location, String country) {
        List<UserResponse> members = users.findLocatedUsers().stream()
                .filter(user -> user.getLocation().equalsIgnoreCase(location))
                .filter(user -> country == null || country.isBlank() || user.getCountry().equalsIgnoreCase(country))
                .map(user -> profiles.profile(user, viewer))
                .toList();
        List<PostResponse> cityPosts = posts.findAll().stream()
                .filter(post -> post.getLocation() != null && post.getLocation().equalsIgnoreCase(location))
                .filter(post -> social.canSee(post, viewer))
                .sorted(Comparator.comparing(Post::getCreatedAt).reversed())
                .limit(12)
                .map(post -> postService.get(post.getId(), viewer))
                .toList();
        String nation = country == null || country.isBlank()
                ? members.stream().findFirst().map(UserResponse::country).orElse("")
                : country;
        return new CityGroupResponse(location, nation, members.size(), cityPosts.size(), members, cityPosts);
    }

    public PlaceDetailsResponse place(String location, String country) {
        UserAccount sample = users.findLocatedUsers().stream()
                .filter(user -> user.getLocation().equalsIgnoreCase(location))
                .filter(user -> country == null || country.isBlank() || user.getCountry().equalsIgnoreCase(country))
                .findFirst()
                .orElse(null);
        Double latitude = sample == null ? null : sample.getLatitude();
        Double longitude = sample == null ? null : sample.getLongitude();
        String nation = sample == null ? country : sample.getCountry();
        long members = users.findLocatedUsers().stream()
                .filter(user -> user.getLocation().equalsIgnoreCase(location))
                .count();
        long postCount = posts.findAll().stream()
                .filter(post -> post.getLocation() != null && post.getLocation().equalsIgnoreCase(location) && !post.isHidden())
                .count();
        String query = location + (nation == null || nation.isBlank() ? "" : ", " + nation);
        String encoded = java.net.URLEncoder.encode(query, java.nio.charset.StandardCharsets.UTF_8);
        return new PlaceDetailsResponse(
                location,
                nation,
                latitude,
                longitude,
                location + " has " + members + " members and " + postCount + " public IDs on BIGID.",
                "https://www.google.com/maps/dir/?api=1&destination=" + encoded,
                "https://www.openstreetmap.org/search?query=" + encoded,
                members,
                postCount);
    }

    public TranslateResponse translate(String text, String target) {
        String translated = text;
        if (target != null && target.toLowerCase(Locale.ROOT).startsWith("hi")) {
            String result = text;
            for (Map.Entry<String, String> entry : WORDS.entrySet()) {
                result = result.replaceAll("(?i)\\b" + entry.getKey() + "\\b", entry.getValue());
            }
            translated = result.equals(text) ? "अनुवाद: " + text : result;
        } else if (target != null && target.toLowerCase(Locale.ROOT).startsWith("en")) {
            translated = text;
        } else {
            translated = "[" + target + "] " + text;
        }
        return new TranslateResponse(text, translated, target, "BIGID Assist");
    }

    private List<PostResponse> eventsBetween(UserAccount viewer, Instant from, Instant to, String location, String country) {
        return posts.findByEventDateBetween(from, to).stream()
                .filter(post -> post.getType() == PostType.EVENT && !post.isHidden())
                .filter(post -> social.canSee(post, viewer))
                .filter(post -> location == null || location.isBlank() || (post.getLocation() != null && post.getLocation().equalsIgnoreCase(location)))
                .filter(post -> country == null || country.isBlank() || (post.getCountry() != null && post.getCountry().equalsIgnoreCase(country)))
                .sorted(Comparator.comparing(Post::getEventDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(post -> postService.get(post.getId(), viewer))
                .toList();
    }

    private Post requireOwned(UserAccount user, Long postId) {
        Post post = posts.findById(postId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
        if (!post.getCreatedBy().getId().equals(user.getId()) && !social.isAdmin(user)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the author can manage this post");
        }
        return post;
    }
}
