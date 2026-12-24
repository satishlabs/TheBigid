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
@Table(name = "poll_votes")
@IdClass(PollVote.Key.class)
public class PollVote {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @Id
    @Column(name = "post_id")
    private Long postId;

    @Column(name = "option_id", nullable = false)
    private Long optionId;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getOptionId() { return optionId; }
    public void setOptionId(Long optionId) { this.optionId = optionId; }
    public Instant getCreatedAt() { return createdAt; }

    public static class Key implements Serializable {
        private Long userId;
        private Long postId;
        public Key() {}
        public Key(Long userId, Long postId) {
            this.userId = userId;
            this.postId = postId;
        }
        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            return Objects.equals(userId, key.userId) && Objects.equals(postId, key.postId);
        }
        @Override
        public int hashCode() {
            return Objects.hash(userId, postId);
        }
    }
}
