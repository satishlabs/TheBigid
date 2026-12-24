package com.bigid.repo;

import com.bigid.domain.SavedCollection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedCollectionRepository extends JpaRepository<SavedCollection, Long> {
    List<SavedCollection> findByUserIdOrderByCreatedAtDesc(Long userId);
    Optional<SavedCollection> findByIdAndUserId(Long id, Long userId);
    boolean existsByUserIdAndNameIgnoreCase(Long userId, String name);
}
