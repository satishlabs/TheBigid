package com.bigid.repo;

import com.bigid.domain.EventReminderSent;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventReminderSentRepository extends JpaRepository<EventReminderSent, EventReminderSent.Key> {
    boolean existsByUserIdAndPostId(Long userId, Long postId);
}
