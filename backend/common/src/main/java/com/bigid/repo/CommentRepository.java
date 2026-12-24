package com.bigid.repo;

import com.bigid.domain.Comment;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CommentRepository extends JpaRepository<Comment, Long> {
    List<Comment> findByPostIdOrderByCreatedAtAsc(Long postId);

    @Query("select distinct c.postId from Comment c where c.user.id = :userId")
    List<Long> findPostIdsCommentedBy(@Param("userId") Long userId);
}
