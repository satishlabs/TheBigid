package com.bigid.service;

import com.bigid.domain.EventReminderSent;
import com.bigid.domain.EventRsvp;
import com.bigid.domain.Post;
import com.bigid.domain.PostType;
import com.bigid.repo.EventReminderSentRepository;
import com.bigid.repo.EventRsvpRepository;
import com.bigid.repo.PostRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

    private final PostRepository posts;
    private final EventRsvpRepository rsvps;
    private final EventReminderSentRepository remindersSent;
    private final NotificationService notifications;

    public ReminderService(
            PostRepository posts,
            EventRsvpRepository rsvps,
            EventReminderSentRepository remindersSent,
            NotificationService notifications) {
        this.posts = posts;
        this.rsvps = rsvps;
        this.remindersSent = remindersSent;
        this.notifications = notifications;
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
}
