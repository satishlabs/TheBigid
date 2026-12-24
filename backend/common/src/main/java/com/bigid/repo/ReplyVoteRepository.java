package com.bigid.repo;

import com.bigid.domain.ReplyVote;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReplyVoteRepository extends JpaRepository<ReplyVote, Long> {
    Optional<ReplyVote> findByReplyIdAndUserId(Long replyId, Long userId);
}
