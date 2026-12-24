package com.bigid.repo;

import com.bigid.domain.Reply;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReplyRepository extends JpaRepository<Reply, Long> {
    List<Reply> findByCommentIdOrderByCreatedAtAsc(Long commentId);
}
