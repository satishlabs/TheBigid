package com.bigid.repo;

import com.bigid.domain.SavedView;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedViewRepository extends JpaRepository<SavedView, Long> {
    List<SavedView> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<SavedView> findByIdAndUserId(Long id, Long userId);
}
