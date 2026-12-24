package com.bigid.repo;

import com.bigid.domain.PollVote;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PollVoteRepository extends JpaRepository<PollVote, PollVote.Key> {
    Optional<PollVote> findByUserIdAndPostId(Long userId, Long postId);
    long countByPostId(Long postId);
}
