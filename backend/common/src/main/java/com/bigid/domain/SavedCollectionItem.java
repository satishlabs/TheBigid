package com.bigid.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.IdClass;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.Instant;
import java.util.Objects;

@Entity
@Table(name = "saved_collection_items")
@IdClass(SavedCollectionItem.Key.class)
public class SavedCollectionItem {

    @Id
    @Column(name = "collection_id")
    private Long collectionId;

    @Id
    @Column(name = "post_id")
    private Long postId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getCollectionId() { return collectionId; }
    public void setCollectionId(Long collectionId) { this.collectionId = collectionId; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Instant getCreatedAt() { return createdAt; }

    public static class Key implements Serializable {
        private Long collectionId;
        private Long postId;
        public Key() {}
        public Key(Long collectionId, Long postId) {
            this.collectionId = collectionId;
            this.postId = postId;
        }
        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            return Objects.equals(collectionId, key.collectionId) && Objects.equals(postId, key.postId);
        }
        @Override
        public int hashCode() {
            return Objects.hash(collectionId, postId);
        }
    }
}
