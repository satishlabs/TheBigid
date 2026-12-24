package com.bigid.repo;

import com.bigid.domain.ModerationAction;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ModerationActionRepository extends JpaRepository<ModerationAction, Long> {
    List<ModerationAction> findByPostIdOrderByCreatedAtDesc(Long postId);

    List<ModerationAction> findTop50ByOrderByCreatedAtDesc();
}
