package com.bigid.repo;

import com.bigid.domain.SavedCollectionItem;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedCollectionItemRepository extends JpaRepository<SavedCollectionItem, SavedCollectionItem.Key> {
    List<SavedCollectionItem> findByCollectionIdOrderByCreatedAtDesc(Long collectionId);
    long countByCollectionId(Long collectionId);
    void deleteByCollectionIdAndPostId(Long collectionId, Long postId);
}
