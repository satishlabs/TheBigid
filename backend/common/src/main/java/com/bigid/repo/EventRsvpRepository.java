package com.bigid.repo;

import com.bigid.domain.EventRsvp;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRsvpRepository extends JpaRepository<EventRsvp, EventRsvp.Key> {
    Optional<EventRsvp> findByUserIdAndPostId(Long userId, Long postId);
    List<EventRsvp> findByPostId(Long postId);
    List<EventRsvp> findByReminderTrue();
    long countByPostId(Long postId);
    void deleteByUserIdAndPostId(Long userId, Long postId);
}
