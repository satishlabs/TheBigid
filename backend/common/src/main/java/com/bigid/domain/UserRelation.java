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
@Table(name = "user_relations")
@IdClass(UserRelation.Key.class)
public class UserRelation {

    @Id
    @Column(name = "actor_id")
    private Long actorId;

    @Id
    @Column(name = "target_id")
    private Long targetId;

    @Column(nullable = false, length = 16)
    private String kind;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    public Long getActorId() { return actorId; }
    public void setActorId(Long actorId) { this.actorId = actorId; }
    public Long getTargetId() { return targetId; }
    public void setTargetId(Long targetId) { this.targetId = targetId; }
    public String getKind() { return kind; }
    public void setKind(String kind) { this.kind = kind; }

    public static class Key implements Serializable {
        private Long actorId;
        private Long targetId;

        public Key() {}

        public Key(Long actorId, Long targetId) {
            this.actorId = actorId;
            this.targetId = targetId;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) return true;
            if (!(other instanceof Key key)) return false;
            return Objects.equals(actorId, key.actorId) && Objects.equals(targetId, key.targetId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(actorId, targetId);
        }
    }
}
