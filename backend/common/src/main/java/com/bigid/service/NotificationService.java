package com.bigid.service;

import com.bigid.domain.Notification;
import com.bigid.domain.UserAccount;
import com.bigid.dto.ApiDtos.NotificationResponse;
import com.bigid.event.DomainEvent;
import com.bigid.event.EventPublisher;
import com.bigid.exception.ApiException;
import com.bigid.repo.NotificationRepository;
import com.bigid.repo.UserAccountRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationService {

    private final NotificationRepository notifications;
    private final UserAccountRepository users;
    private final EventPublisher events;

    public NotificationService(NotificationRepository notifications, UserAccountRepository users, EventPublisher events) {
        this.notifications = notifications;
        this.users = users;
        this.events = events;
    }

    @Transactional
    public void notify(Long recipientId, Long actorId, Long postId, String type, String message) {
        if (recipientId == null || recipientId.equals(actorId)) {
            return;
        }
        Notification notification = new Notification();
        notification.setRecipientId(recipientId);
        notification.setActorId(actorId);
        notification.setPostId(postId);
        notification.setType(type);
        notification.setMessage(message);
        notifications.save(notification);
        users.findById(recipientId).ifPresent(user -> user.setNotificationCount(user.getNotificationCount() + 1));
        events.publish(EventPublisher.NOTIFICATIONS, DomainEvent.of(type, actorId, recipientId, postId, message));
    }

    public List<NotificationResponse> list(UserAccount user) {
        return notifications.findByRecipientIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public NotificationResponse markRead(UserAccount user, Long id) {
        Notification notification = notifications.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Notification not found"));
        if (!notification.getRecipientId().equals(user.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Cannot update this notification");
        }
        notification.setStatus("READ");
        refreshCount(user);
        return toResponse(notification);
    }

    @Transactional
    public void markAllViewed(UserAccount user) {
        notifications.findByRecipientIdOrderByCreatedAtDesc(user.getId())
                .forEach(notification -> notification.setStatus("READ"));
        user.setNotificationCount(0);
    }

    private void refreshCount(UserAccount user) {
        user.setNotificationCount((int) notifications.countByRecipientIdAndStatus(user.getId(), "NEW"));
    }

    private NotificationResponse toResponse(Notification notification) {
        String actorUsername = notification.getActorId() == null
                ? null
                : users.findById(notification.getActorId()).map(UserAccount::getUsername).orElse(null);
        return new NotificationResponse(
                notification.getId(),
                notification.getType(),
                notification.getStatus(),
                notification.getMessage(),
                notification.getPostId(),
                notification.getActorId(),
                actorUsername,
                notification.getCreatedAt());
    }
}
