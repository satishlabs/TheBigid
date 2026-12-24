package com.bigid.service;

import com.bigid.domain.SavedCollection;
import com.bigid.domain.SavedCollectionItem;
import com.bigid.domain.UserAccount;
import com.bigid.dto.ApiDtos.CollectionResponse;
import com.bigid.exception.ApiException;
import com.bigid.repo.PostRepository;
import com.bigid.repo.SavedCollectionItemRepository;
import com.bigid.repo.SavedCollectionRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CollectionService {

    private final SavedCollectionRepository collections;
    private final SavedCollectionItemRepository items;
    private final PostRepository posts;

    public CollectionService(
            SavedCollectionRepository collections,
            SavedCollectionItemRepository items,
            PostRepository posts) {
        this.collections = collections;
        this.items = items;
        this.posts = posts;
    }

    public List<CollectionResponse> list(UserAccount user) {
        return collections.findByUserIdOrderByCreatedAtDesc(user.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public CollectionResponse create(UserAccount user, String name) {
        if (collections.existsByUserIdAndNameIgnoreCase(user.getId(), name.trim())) {
            throw new ApiException(HttpStatus.CONFLICT, "A collection with this name already exists");
        }
        SavedCollection collection = new SavedCollection();
        collection.setUserId(user.getId());
        collection.setName(name.trim());
        collections.save(collection);
        return toResponse(collection);
    }

    @Transactional
    public CollectionResponse add(UserAccount user, Long collectionId, Long postId) {
        SavedCollection collection = require(user, collectionId);
        posts.findById(postId).orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Post not found"));
        SavedCollectionItem.Key key = new SavedCollectionItem.Key(collectionId, postId);
        if (!items.existsById(key)) {
            SavedCollectionItem item = new SavedCollectionItem();
            item.setCollectionId(collectionId);
            item.setPostId(postId);
            items.save(item);
        }
        return toResponse(collection);
    }

    public List<Long> posts(UserAccount user, Long collectionId) {
        require(user, collectionId);
        return items.findByCollectionIdOrderByCreatedAtDesc(collectionId).stream()
                .map(SavedCollectionItem::getPostId)
                .toList();
    }

    @Transactional
    public void removePost(UserAccount user, Long collectionId, Long postId) {
        require(user, collectionId);
        items.deleteByCollectionIdAndPostId(collectionId, postId);
    }

    @Transactional
    public void delete(UserAccount user, Long collectionId) {
        collections.delete(require(user, collectionId));
    }

    private SavedCollection require(UserAccount user, Long collectionId) {
        return collections.findByIdAndUserId(collectionId, user.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Collection not found"));
    }

    private CollectionResponse toResponse(SavedCollection collection) {
        return new CollectionResponse(
                collection.getId(),
                collection.getName(),
                (int) items.countByCollectionId(collection.getId()),
                collection.getCreatedAt());
    }
}
