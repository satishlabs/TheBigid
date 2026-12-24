package com.bigid.service;

import com.bigid.domain.UserAccount;
import com.bigid.domain.UserConnection;
import com.bigid.domain.UserRelation;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.exception.ApiException;
import com.bigid.repo.PostRepository;
import com.bigid.repo.UserAccountRepository;
import com.bigid.repo.UserConnectionRepository;
import com.bigid.repo.UserFollowRepository;
import com.bigid.repo.UserRelationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ProfileService {

    private final UserAccountRepository users;
    private final UserFollowRepository follows;
    private final UserRelationRepository relations;
    private final UserConnectionRepository connections;
    private final PostRepository posts;

    public ProfileService(
            UserAccountRepository users,
            UserFollowRepository follows,
            UserRelationRepository relations,
            UserConnectionRepository connections,
            PostRepository posts) {
        this.users = users;
        this.follows = follows;
        this.relations = relations;
        this.connections = connections;
        this.posts = posts;
    }

    public UserResponse profile(String username, UserAccount viewer) {
        UserAccount user = users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return profile(user, viewer);
    }

    public UserResponse profile(UserAccount user, UserAccount viewer) {
        String relation = viewer == null ? null : relations.findByActorIdAndTargetId(viewer.getId(), user.getId()).map(UserRelation::getKind).orElse(null);
        boolean self = viewer != null && viewer.getId().equals(user.getId());
        return new UserResponse(
                user.getId(),
                user.getUsername(),
                self ? user.getEmail() : null,
                user.getLocation(),
                user.getCountry(),
                user.getLongitude(),
                user.getLatitude(),
                user.getUserType(),
                user.getAvatarPath(),
                user.getDateOfBirth(),
                self ? user.getNotificationCount() : 0,
                self ? user.getPushAvailable() : 0,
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
        UserAccount user = users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return follows.findByFollowingId(user.getId()).stream()
                .map(follow -> users.findById(follow.getFollowerId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .map(member -> profile(member, viewer))
                .toList();
    }

    public List<UserResponse> following(String username, UserAccount viewer) {
        UserAccount user = users.findByUsername(username)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return follows.findByFollowerId(user.getId()).stream()
                .map(follow -> users.findById(follow.getFollowingId()).orElse(null))
                .filter(java.util.Objects::nonNull)
                .map(member -> profile(member, viewer))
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
}
