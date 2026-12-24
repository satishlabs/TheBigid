package com.bigid.repo;

import com.bigid.domain.SavedPost;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedPostRepository extends JpaRepository<SavedPost, SavedPost.SavedPostId> {
    boolean existsByUserIdAndPostId(Long userId, Long postId);
    void deleteByUserIdAndPostId(Long userId, Long postId);
    List<SavedPost> findByUserIdOrderByCreatedAtDesc(Long userId);
}
