package com.bigid.service;

import com.bigid.domain.Comment;
import com.bigid.domain.CommentVote;
import com.bigid.domain.Post;
import com.bigid.domain.PostCategory;
import com.bigid.domain.PostFollow;
import com.bigid.domain.PostType;
import com.bigid.domain.PostVote;
import com.bigid.domain.Reply;
import com.bigid.domain.ReplyVote;
import com.bigid.domain.SavedPost;
import com.bigid.domain.UserAccount;
import com.bigid.domain.VoteType;
import com.bigid.dto.ApiDtos.CommentRequest;
import com.bigid.dto.ApiDtos.CommentResponse;
import com.bigid.dto.ApiDtos.CreatePostRequest;
import com.bigid.dto.ApiDtos.HeatPoint;
import com.bigid.dto.ApiDtos.MapPoint;
import com.bigid.dto.ApiDtos.PageResponse;
import com.bigid.dto.ApiDtos.PostResponse;
import com.bigid.dto.ApiDtos.ReplyResponse;
import com.bigid.dto.ApiDtos.TagCount;
import com.bigid.dto.ApiDtos.VoteRequest;
import com.bigid.dto.ApiDtos.VoteState;
import com.bigid.exception.ApiException;
import com.bigid.repo.CommentRepository;
import com.bigid.repo.CommentVoteRepository;
import com.bigid.repo.PostFollowRepository;
import com.bigid.repo.PostRepository;
import com.bigid.repo.PostVoteRepository;
import com.bigid.repo.ReplyRepository;
import com.bigid.repo.ReplyVoteRepository;
import com.bigid.repo.EventRsvpRepository;
import com.bigid.repo.SavedPostRepository;
import com.bigid.repo.UserAccountRepository;
import com.bigid.domain.EventRsvp;
import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostService {

    private final PostRepository posts;
    private final PostVoteRepository postVotes;
    private final CommentRepository comments;
    private final ReplyRepository replies;
    private final CommentVoteRepository commentVotes;
    private final ReplyVoteRepository replyVotes;
    private final SavedPostRepository savedPosts;
    private final PostFollowRepository follows;
    private final UserAccountRepository users;
    private final NotificationService notifications;
    private final SocialService social;
    private final EventRsvpRepository rsvps;
    private final EventPublisher events;
    private final int pushDailyLimit;

    public PostService(
            PostRepository posts,
            PostVoteRepository postVotes,
            CommentRepository comments,
            ReplyRepository replies,
            CommentVoteRepository commentVotes,
            ReplyVoteRepository replyVotes,
            SavedPostRepository savedPosts,
            PostFollowRepository follows,
            UserAccountRepository users,
            NotificationService notifications,
            @org.springframework.context.annotation.Lazy SocialService social,
            EventRsvpRepository rsvps,
            EventPublisher events,
            @Value("${bigid.push-daily-limit}") int pushDailyLimit) {
        this.posts = posts;
        this.postVotes = postVotes;
        this.comments = comments;
        this.replies = replies;
        this.commentVotes = commentVotes;
        this.replyVotes = replyVotes;
        this.savedPosts = savedPosts;
        this.follows = follows;
        this.users = users;
        this.notifications = notifications;
        this.social = social;
        this.rsvps = rsvps;
        this.events = events;
        this.pushDailyLimit = pushDailyLimit;
    }

    @Transactional
    public PostResponse create(UserAccount author, CreatePostRequest request) {
        validateCreate(request);
        Post post = new Post();
        post.setTitle(request.title());
        post.setBody(request.body());
        post.setType(request.type());
        post.setCategory(request.category());
        post.setUserInputCategory(request.userInputCategory());
        post.setLongitude(request.longitude());
        post.setLatitude(request.latitude());
        post.setLocation(request.location());
        post.setCountry(request.country());
        post.setImagePath(request.imagePath());
        post.setCreatedBy(author);
        post.setAnonymous(request.anonymous());
        post.setNsfw(request.nsfw());
        post.setToField(request.toField());
        post.setFromField(request.fromField());
        post.setEventDate(request.eventDate());
        post.setTags(normalizeTags(request.tags()));
        posts.save(post);
        social.deleteDraft(author);
        events.publish(EventPublisher.POSTS, DomainEvent.of("POST_CREATED", author.getId(), author.getId(), post.getId(), post.getTitle()));
        return toResponse(post, author);
    }

    @Transactional
    public PostResponse update(UserAccount author, Long postId, CreatePostRequest request) {
        validateCreate(request);
        Post post = requirePost(postId);
        if (!post.getCreatedBy().getId().equals(author.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the author can edit this post");
        }
        post.setTitle(request.title());
        post.setBody(request.body());
        post.setType(request.type());
        post.setCategory(request.category());
        post.setUserInputCategory(request.userInputCategory());
        post.setLongitude(request.longitude());
        post.setLatitude(request.latitude());
        post.setLocation(request.location());
        post.setCountry(request.country());
        post.setImagePath(request.imagePath());
        post.setAnonymous(request.anonymous());
        post.setNsfw(request.nsfw());
        post.setToField(request.toField());
        post.setFromField(request.fromField());
        post.setEventDate(request.eventDate());
        post.setTags(normalizeTags(request.tags()));
        post.setUpdatedAt(Instant.now());
        return toResponse(post, author);
    }

    @Transactional
    public void delete(UserAccount author, Long postId) {
        Post post = requirePost(postId);
        if (!post.getCreatedBy().getId().equals(author.getId()) && !social.isAdmin(author)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the author can delete this post");
        }
        post.setAcceptedCommentId(null);
        posts.saveAndFlush(post);
        posts.delete(post);
    }

    @Transactional(readOnly = true)
    public PageResponse<PostResponse> feed(
            UserAccount viewer,
            String sort,
            String types,
            String categories,
            boolean includeNsfw,
            boolean toFromOnly,
            String q,
            int page,
            int size) {
        String criteria = sort == null ? "recent" : sort.toLowerCase(Locale.ROOT);
        if (viewer != null && "saved".equals(criteria)) {
            List<PostResponse> saved = savedPosts.findByUserIdOrderByCreatedAtDesc(viewer.getId()).stream()
                    .map(SavedPost::getPostId)
                    .map(posts::findById)
                    .flatMap(optional -> optional.stream())
                    .filter(post -> social.canSee(post, viewer))
                    .map(post -> toResponse(post, viewer))
                    .toList();
            return slice(saved, page, size);
        }
        if (viewer != null && "following".equals(criteria)) {
            Set<Long> followedPostIds = follows.findByFollowerId(viewer.getId()).stream()
                    .map(PostFollow::getPostId)
                    .collect(Collectors.toSet());
            Set<Long> followedPeople = new HashSet<>(social.followedPeopleIds(viewer));
            List<PostResponse> followed = posts.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                    .filter(post -> followedPostIds.contains(post.getId()) || followedPeople.contains(post.getCreatedBy().getId()))
                    .filter(post -> social.canSee(post, viewer))
                    .map(post -> toResponse(post, viewer))
                    .toList();
            return slice(followed, page, size);
        }
        if (viewer != null && "myposts".equals(criteria)) {
            Page<Post> mine = posts.findByCreatedById(viewer.getId(), PageRequest.of(Math.max(page, 0), size, Sort.by(Sort.Direction.DESC, "createdAt")));
            return toPage(mine, viewer);
        }

        Sort sortSpec = switch (criteria) {
            case "vote" -> Sort.by(Sort.Direction.DESC, "voteCount");
            case "discussed" -> Sort.by(Sort.Direction.DESC, "commentsCount");
            case "rising" -> Sort.by(Sort.Direction.DESC, "pushCount");
            case "quality" -> Sort.by(Sort.Direction.DESC, "savedCount");
            default -> Sort.by(Sort.Direction.DESC, "createdAt");
        };
        Set<PostType> typeSet = parseTypes(types);
        Set<PostCategory> categorySet = parseCategories(categories);
        if (viewer != null && "recent".equals(criteria)) {
            List<Post> matched = new ArrayList<>(posts.search(
                    typeSet.isEmpty() ? List.of(PostType.GENERAL) : typeSet,
                    typeSet.isEmpty(),
                    categorySet.isEmpty() ? List.of(PostCategory.CASUAL) : categorySet,
                    categorySet.isEmpty(),
                    includeNsfw,
                    toFromOnly,
                    q,
                    Pageable.unpaged()).getContent());
            matched.removeIf(post -> !social.canSee(post, viewer));
            matched.sort(Comparator
                    .comparing((Post post) -> viewer.getId().equals(post.getCreatedBy().getId()) ? 0 : 1)
                    .thenComparing(Post::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder())));
            return slice(matched.stream().map(post -> toResponse(post, viewer)).toList(), page, size);
        }
        if (viewer != null) {
            List<Post> matched = new ArrayList<>(posts.search(
                    typeSet.isEmpty() ? List.of(PostType.GENERAL) : typeSet,
                    typeSet.isEmpty(),
                    categorySet.isEmpty() ? List.of(PostCategory.CASUAL) : categorySet,
                    categorySet.isEmpty(),
                    includeNsfw,
                    toFromOnly,
                    q,
                    Pageable.unpaged(sortSpec)).getContent());
            matched.removeIf(post -> !social.canSee(post, viewer));
            return slice(matched.stream().map(post -> toResponse(post, viewer)).toList(), page, size);
        }
        Page<Post> result = posts.search(
                typeSet.isEmpty() ? List.of(PostType.GENERAL) : typeSet,
                typeSet.isEmpty(),
                categorySet.isEmpty() ? List.of(PostCategory.CASUAL) : categorySet,
                categorySet.isEmpty(),
                includeNsfw,
                toFromOnly,
                q,
                PageRequest.of(Math.max(page, 0), size, sortSpec));
        return toPage(result, viewer);
    }

    @Transactional(readOnly = true)
    public List<TagCount> tags() {
        Map<String, Long> counts = new HashMap<>();
        for (Post post : posts.findAll()) {
            if (post.isNsfw() || post.isHidden()) {
                continue;
            }
            for (String tag : post.getTags()) {
                if (tag != null && !tag.isBlank()) {
                    counts.merge(tag, 1L, Long::sum);
                }
            }
        }
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .map(entry -> new TagCount(entry.getKey(), entry.getValue()))
                .toList();
    }

    @Transactional(readOnly = true)
    public PostResponse get(Long id, UserAccount viewer) {
        Post post = requirePost(id);
        if (!social.canSee(post, viewer)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Post not found");
        }
        return toResponse(post, viewer);
    }

    @Transactional(readOnly = true)
    public List<PostResponse> userPosts(String username, UserAccount viewer) {
        UserAccount owner = users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        boolean ownerView = viewer != null && viewer.getId().equals(owner.getId());
        return posts.findByCreatedById(owner.getId(), PageRequest.of(0, 100, Sort.by(Sort.Direction.DESC, "createdAt")))
                .stream()
                .filter(post -> ownerView || social.canSee(post, viewer))
                .map(post -> toResponse(post, viewer))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<PostResponse> commentedPosts(UserAccount user) {
        return comments.findPostIdsCommentedBy(user.getId()).stream()
                .map(posts::findById)
                .flatMap(optional -> optional.stream())
                .filter(post -> social.canSee(post, user))
                .map(post -> toResponse(post, user))
                .toList();
    }

    @Transactional
    public PostResponse vote(UserAccount user, Long postId, VoteRequest request) {
        Post post = requirePost(postId);
        PostVote vote = postVotes.findByPostIdAndUserId(postId, user.getId()).orElseGet(() -> {
            PostVote created = new PostVote();
            created.setPostId(postId);
            created.setUserId(user.getId());
            return created;
        });
        switch (request.type()) {
            case UP -> {
                if (vote.isUpVote()) {
                    vote.setUpVote(false);
                    post.setVoteCount(post.getVoteCount() - 1);
                } else {
                    if (vote.isDownVote()) {
                        vote.setDownVote(false);
                        post.setVoteCount(post.getVoteCount() + 1);
                    }
                    vote.setUpVote(true);
                    post.setVoteCount(post.getVoteCount() + 1);
                    notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "LIKE", user.getUsername() + " liked your post");
                }
                vote.setVoteType(vote.isUpVote() ? "UP" : null);
            }
            case DOWN -> {
                if (vote.isDownVote()) {
                    vote.setDownVote(false);
                    post.setVoteCount(post.getVoteCount() + 1);
                } else {
                    if (vote.isUpVote()) {
                        vote.setUpVote(false);
                        post.setVoteCount(post.getVoteCount() - 1);
                    }
                    vote.setDownVote(true);
                    post.setVoteCount(post.getVoteCount() - 1);
                    notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "DISLIKE", user.getUsername() + " disliked your post");
                }
                vote.setVoteType(vote.isDownVote() ? "DOWN" : null);
            }
            case PUSH -> {
                refreshPushQuota(user);
                if (!vote.isPushed()) {
                    if (user.getPushAvailable() <= 0) {
                        throw new ApiException(HttpStatus.BAD_REQUEST, "Daily push limit reached");
                    }
                    vote.setPushed(true);
                    post.setPushCount(post.getPushCount() + 1);
                    user.setPushAvailable(user.getPushAvailable() - 1);
                    notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "PUSH", user.getUsername() + " pushed your post");
                }
            }
            case NSFW -> {
                vote.setReportedNsfw(true);
                vote.setNsfwReason(request.reason());
                post.setNsfw(true);
                notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "NSFW", user.getUsername() + " reported your post");
            }
        }
        vote.setUpdatedAt(Instant.now());
        postVotes.save(vote);
        post.setPopularity(post.getVoteCount() + post.getPushCount() + post.getSavedCount());
        post.setUpdatedAt(Instant.now());
        return toResponse(post, user);
    }

    @Transactional
    public CommentResponse addComment(UserAccount user, Long postId, CommentRequest request) {
        Post post = requirePost(postId);
        Comment comment = new Comment();
        comment.setPostId(postId);
        comment.setUser(user);
        comment.setContent(request.content());
        comments.save(comment);
        post.setCommentsCount(post.getCommentsCount() + 1);
        notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "NEWCOMMENT", user.getUsername() + " commented on your post");
        notifyFollowers(post, user, "NEWCOMMENT");
        social.notifyMentions(user, postId, request.content());
        return toComment(comment);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(Long postId) {
        requirePost(postId);
        return comments.findByPostIdOrderByCreatedAtAsc(postId).stream().map(this::toComment).toList();
    }

    @Transactional
    public ReplyResponse addReply(UserAccount user, Long commentId, CommentRequest request) {
        Comment comment = comments.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
        Reply reply = new Reply();
        reply.setCommentId(commentId);
        reply.setPostId(comment.getPostId());
        reply.setUser(user);
        reply.setContent(request.content());
        replies.save(reply);
        notifications.notify(comment.getUser().getId(), user.getId(), comment.getPostId(), "REPLY", user.getUsername() + " replied to your comment");
        social.notifyMentions(user, comment.getPostId(), request.content());
        return toReply(reply);
    }

    @Transactional
    public CommentResponse voteComment(UserAccount user, Long commentId, VoteType type) {
        if (type != VoteType.UP && type != VoteType.DOWN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Comment votes must be UP or DOWN");
        }
        Comment comment = comments.findById(commentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Comment not found"));
        CommentVote vote = commentVotes.findByCommentIdAndUserId(commentId, user.getId()).orElseGet(() -> {
            CommentVote created = new CommentVote();
            created.setCommentId(commentId);
            created.setUserId(user.getId());
            return created;
        });
        int delta = 0;
        if (vote.getVoteType() == null) {
            delta = type == VoteType.UP ? 1 : -1;
        } else if (!vote.getVoteType().equals(type.name())) {
            delta = type == VoteType.UP ? 2 : -2;
        }
        vote.setVoteType(type.name());
        commentVotes.save(vote);
        comment.setLikeCount(comment.getLikeCount() + delta);
        return toComment(comment);
    }

    @Transactional
    public ReplyResponse voteReply(UserAccount user, Long replyId) {
        Reply reply = replies.findById(replyId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Reply not found"));
        if (replyVotes.findByReplyIdAndUserId(replyId, user.getId()).isEmpty()) {
            ReplyVote vote = new ReplyVote();
            vote.setReplyId(replyId);
            vote.setUserId(user.getId());
            replyVotes.save(vote);
            reply.setLikeCount(reply.getLikeCount() + 1);
        }
        return toReply(reply);
    }

    @Transactional
    public PostResponse save(UserAccount user, Long postId) {
        Post post = requirePost(postId);
        if (!savedPosts.existsByUserIdAndPostId(user.getId(), postId)) {
            SavedPost saved = new SavedPost();
            saved.setUserId(user.getId());
            saved.setPostId(postId);
            savedPosts.save(saved);
            post.setSavedCount(post.getSavedCount() + 1);
            notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "SAVE", user.getUsername() + " saved your post");
        }
        return toResponse(post, user);
    }

    @Transactional
    public PostResponse unsave(UserAccount user, Long postId) {
        Post post = requirePost(postId);
        if (savedPosts.existsByUserIdAndPostId(user.getId(), postId)) {
            savedPosts.deleteByUserIdAndPostId(user.getId(), postId);
            post.setSavedCount(Math.max(0, post.getSavedCount() - 1));
        }
        return toResponse(post, user);
    }

    @Transactional
    public PostResponse follow(UserAccount user, Long postId) {
        Post post = requirePost(postId);
        if (post.getCreatedBy().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "You cannot follow your own post");
        }
        follows.findByPostIdAndFollowerId(postId, user.getId()).orElseGet(() -> {
            PostFollow follow = new PostFollow();
            follow.setPostId(postId);
            follow.setFollowerId(user.getId());
            follow.setFollowingId(post.getCreatedBy().getId());
            notifications.notify(post.getCreatedBy().getId(), user.getId(), postId, "FOLLOWING", user.getUsername() + " followed your post");
            return follows.save(follow);
        });
        return toResponse(post, user);
    }

    @Transactional
    public PostResponse setNotifications(UserAccount user, Long postId, boolean enabled) {
        PostFollow follow = follows.findByPostIdAndFollowerId(postId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST, "Follow the post first"));
        follow.setNotificationsEnabled(enabled);
        return toResponse(requirePost(postId), user);
    }

    @Transactional
    public PostResponse updateTags(UserAccount user, Long postId, Set<String> tags) {
        Post post = requirePost(postId);
        if (!post.getCreatedBy().getId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only the author can change tags");
        }
        post.setTags(normalizeTags(tags));
        post.setUpdatedAt(Instant.now());
        return toResponse(post, user);
    }

    @Transactional(readOnly = true)
    public List<MapPoint> currentMap() {
        return posts.findMappedPosts().stream()
                .map(post -> new MapPoint(post.getId(), post.getTitle(), post.getType(), post.getLatitude(), post.getLongitude(), post.getLocation(), post.getCountry()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<HeatPoint> heatmap() {
        Map<String, Long> counts = posts.findMappedPosts().stream()
                .collect(Collectors.groupingBy(post -> post.getCountry() == null || post.getCountry().isBlank() ? "Unknown" : post.getCountry(), Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .map(entry -> new HeatPoint(entry.getKey(), entry.getValue()))
                .toList();
    }

    private void notifyFollowers(Post post, UserAccount actor, String type) {
        follows.findByPostId(post.getId()).stream()
                .filter(PostFollow::isNotificationsEnabled)
                .forEach(follow -> notifications.notify(
                        follow.getFollowerId(),
                        actor.getId(),
                        post.getId(),
                        type,
                        actor.getUsername() + " updated a post you follow"));
    }

    private void refreshPushQuota(UserAccount user) {
        LocalDate today = LocalDate.now();
        if (user.getPushResetOn() == null || !today.equals(user.getPushResetOn())) {
            user.setPushAvailable(pushDailyLimit);
            user.setPushResetOn(today);
        }
    }

    private Post requirePost(Long id) {
        return posts.findById(id).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
    }

    private PageResponse<PostResponse> toPage(Page<Post> page, UserAccount viewer) {
        return new PageResponse<>(
                page.getContent().stream().map(post -> toResponse(post, viewer)).toList(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages());
    }

    private PageResponse<PostResponse> slice(List<PostResponse> items, int page, int size) {
        int from = Math.min(Math.max(page, 0) * size, items.size());
        int to = Math.min(from + size, items.size());
        int totalPages = size == 0 ? 0 : (int) Math.ceil(items.size() / (double) size);
        return new PageResponse<>(items.subList(from, to), page, size, items.size(), totalPages);
    }

    private PostResponse toResponse(Post post, UserAccount viewer) {
        UserAccount author = post.getCreatedBy();
        boolean saved = viewer != null && savedPosts.existsByUserIdAndPostId(viewer.getId(), post.getId());
        PostFollow follow = viewer == null ? null : follows.findByPostIdAndFollowerId(post.getId(), viewer.getId()).orElse(null);
        PostVote vote = viewer == null ? null : postVotes.findByPostIdAndUserId(post.getId(), viewer.getId()).orElse(null);
        String username = post.isAnonymous() ? "Anonymous" : author.getUsername();
        String avatar = post.isAnonymous() ? null : author.getAvatarPath();
        return new PostResponse(
                post.getId(),
                post.getTitle(),
                post.getBody(),
                post.getTags() == null ? Set.of() : Set.copyOf(post.getTags()),
                post.getType(),
                post.getCategory(),
                post.getUserInputCategory(),
                post.getLongitude(),
                post.getLatitude(),
                post.getLocation(),
                post.getCountry(),
                post.getImagePath(),
                post.isAnonymous(),
                post.isNsfw(),
                post.getToField(),
                post.getFromField(),
                post.getEventDate(),
                post.getVoteCount(),
                post.getCommentsCount(),
                post.getSavedCount(),
                post.getPushCount(),
                post.getCreatedAt(),
                post.isAnonymous() ? null : author.getId(),
                username,
                avatar,
                saved,
                follow != null,
                follow != null && follow.isNotificationsEnabled(),
                vote == null ? new VoteState(false, false, false, false)
                        : new VoteState(vote.isUpVote(), vote.isDownVote(), vote.isPushed(), vote.isReportedNsfw()),
                post.isHidden(),
                post.getAcceptedCommentId(),
                (int) rsvps.countByPostId(post.getId()),
                viewer != null && rsvps.findByUserIdAndPostId(viewer.getId(), post.getId()).isPresent(),
                viewer != null && rsvps.findByUserIdAndPostId(viewer.getId(), post.getId()).map(EventRsvp::isReminder).orElse(false),
                post.getViewCount(),
                post.getPinnedCommentId(),
                false);
    }

    public CommentResponse commentView(Comment comment) {
        return toComment(comment);
    }

    private CommentResponse toComment(Comment comment) {
        List<ReplyResponse> replyResponses = replies.findByCommentIdOrderByCreatedAtAsc(comment.getId()).stream()
                .map(this::toReply)
                .toList();
        return new CommentResponse(
                comment.getId(),
                comment.getPostId(),
                comment.getContent(),
                comment.getUser().getUsername(),
                comment.getLikeCount(),
                comment.getCreatedAt(),
                comment.isAccepted(),
                comment.isPinned(),
                comment.getUpdatedAt(),
                replyResponses);
    }

    private ReplyResponse toReply(Reply reply) {
        return new ReplyResponse(
                reply.getId(),
                reply.getCommentId(),
                reply.getContent(),
                reply.getUser().getUsername(),
                reply.getLikeCount(),
                reply.getCreatedAt());
    }

    private Set<String> normalizeTags(Collection<String> tags) {
        if (tags == null) {
            return new HashSet<>();
        }
        return tags.stream()
                .filter(Objects::nonNull)
                .map(String::trim)
                .filter(tag -> !tag.isBlank())
                .map(tag -> tag.toLowerCase(Locale.ROOT))
                .collect(Collectors.toCollection(HashSet::new));
    }

    private void validateCreate(CreatePostRequest request) {
        if (request.category() == PostCategory.____ && (request.userInputCategory() == null || request.userInputCategory().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Custom category is required");
        }
        if (request.type() == PostType.EVENT && request.eventDate() == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Event date is required");
        }
        if (request.type() == PostType.VISUAL && (request.imagePath() == null || request.imagePath().isBlank())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A photo is required for a visual ID");
        }
        if (request.type() == PostType.LINK && firstUrl(request.title()) == null && firstUrl(request.body()) == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "A link ID must include a URL");
        }
    }

    private String firstUrl(String text) {
        if (text == null) {
            return null;
        }
        var matcher = java.util.regex.Pattern.compile("https?://\\S+", java.util.regex.Pattern.CASE_INSENSITIVE).matcher(text);
        return matcher.find() ? matcher.group() : null;
    }

    private Set<PostType> parseTypes(String types) {
        if (types == null || types.isBlank()) {
            return Set.of();
        }
        return Arrays.stream(types.split(","))
                .map(String::trim)
                .filter(value -> !value.isBlank())
                .map(value -> PostType.valueOf(value.toUpperCase(Locale.ROOT)))
                .collect(Collectors.toSet());
    }

    private Set<PostCategory> parseCategories(String categories) {
        if (categories == null || categories.isBlank()) {
            return Set.of();
        }
        Set<PostCategory> parsed = new HashSet<>();
        for (String value : categories.split(",")) {
            String trimmed = value.trim();
            if (!trimmed.isBlank()) {
                parsed.add(PostCategory.valueOf(trimmed.toUpperCase(Locale.ROOT).equals("____") ? "____" : trimmed.toUpperCase(Locale.ROOT)));
            }
        }
        return parsed;
    }
}
