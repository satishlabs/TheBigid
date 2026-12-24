package com.bigid.repo;

import com.bigid.domain.UserFollow;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserFollowRepository extends JpaRepository<UserFollow, UserFollow.Key> {
    boolean existsByFollowerIdAndFollowingId(Long followerId, Long followingId);
    List<UserFollow> findByFollowerId(Long followerId);
    List<UserFollow> findByFollowingId(Long followingId);
    long countByFollowerId(Long followerId);
    long countByFollowingId(Long followingId);
    void deleteByFollowerIdAndFollowingId(Long followerId, Long followingId);
}
