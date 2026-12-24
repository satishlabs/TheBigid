package com.bigid.repo;

import com.bigid.domain.UserRelation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRelationRepository extends JpaRepository<UserRelation, UserRelation.Key> {
    Optional<UserRelation> findByActorIdAndTargetId(Long actorId, Long targetId);
    List<UserRelation> findByActorId(Long actorId);
    List<UserRelation> findByTargetId(Long targetId);
    void deleteByActorIdAndTargetId(Long actorId, Long targetId);
}
