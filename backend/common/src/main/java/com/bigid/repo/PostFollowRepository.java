package com.bigid.repo;

import com.bigid.domain.PostFollow;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostFollowRepository extends JpaRepository<PostFollow, Long> {
    Optional<PostFollow> findByPostIdAndFollowerId(Long postId, Long followerId);
    List<PostFollow> findByFollowerId(Long followerId);
    List<PostFollow> findByPostId(Long postId);
}
