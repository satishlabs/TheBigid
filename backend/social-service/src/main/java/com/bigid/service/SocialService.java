package com.bigid.service;

import com.bigid.domain.UserAccount;
import com.bigid.domain.UserFollow;
import com.bigid.domain.UserRelation;
import com.bigid.dto.ApiDtos.UserResponse;
import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import com.bigid.exception.ApiException;
import com.bigid.repo.UserAccountRepository;
import com.bigid.repo.UserConnectionRepository;
import com.bigid.repo.UserFollowRepository;
import com.bigid.repo.UserRelationRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SocialService {

    private final UserAccountRepository users;
    private final UserFollowRepository follows;
    private final UserRelationRepository relations;
    private final UserConnectionRepository connections;
    private final NotificationService notifications;
    private final ProfileService profiles;
    private final EventPublisher events;

    public SocialService(
            UserAccountRepository users,
            UserFollowRepository follows,
            UserRelationRepository relations,
            UserConnectionRepository connections,
            NotificationService notifications,
            ProfileService profiles,
            EventPublisher events) {
        this.users = users;
        this.follows = follows;
        this.relations = relations;
        this.connections = connections;
        this.notifications = notifications;
        this.profiles = profiles;
        this.events = events;
    }

    public UserResponse profile(String username, UserAccount viewer) {
        return profiles.profile(username, viewer);
    }

    public List<UserResponse> followers(String username, UserAccount viewer) {
        return profiles.followers(username, viewer);
    }

    public List<UserResponse> following(String username, UserAccount viewer) {
        return profiles.following(username, viewer);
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
            events.publish(EventPublisher.SOCIAL, DomainEvent.of("FOLLOW", actor.getId(), target.getId(), null, actor.getUsername() + " followed " + username));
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
        events.publish(EventPublisher.SOCIAL, DomainEvent.of(kind, actor.getId(), target.getId(), null, actor.getUsername() + " " + kind.toLowerCase() + " " + username));
        return profile(username, actor);
    }

    @Transactional
    public UserResponse clearRelation(UserAccount actor, String username) {
        UserAccount target = requireUser(username);
        relations.deleteByActorIdAndTargetId(actor.getId(), target.getId());
        return profile(username, actor);
    }

    private boolean isBlockedEitherWay(Long left, Long right) {
        return relations.findByActorIdAndTargetId(left, right).map(UserRelation::getKind).filter("BLOCK"::equals).isPresent()
                || relations.findByActorIdAndTargetId(right, left).map(UserRelation::getKind).filter("BLOCK"::equals).isPresent();
    }

    private UserAccount requireUser(String username) {
        return users.findByUsername(username).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }
}
