package com.bigid.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "post_votes")
public class PostVote {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "post_id", nullable = false)
    private Long postId;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "vote_type")
    private String voteType;

    @Column(name = "up_vote")
    private boolean upVote;

    @Column(name = "down_vote")
    private boolean downVote;

    private boolean pushed;

    @Column(name = "reported_nsfw")
    private boolean reportedNsfw;

    @Column(name = "nsfw_reason")
    private String nsfwReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    public Long getId() { return id; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }
    public String getVoteType() { return voteType; }
    public void setVoteType(String voteType) { this.voteType = voteType; }
    public boolean isUpVote() { return upVote; }
    public void setUpVote(boolean upVote) { this.upVote = upVote; }
    public boolean isDownVote() { return downVote; }
    public void setDownVote(boolean downVote) { this.downVote = downVote; }
    public boolean isPushed() { return pushed; }
    public void setPushed(boolean pushed) { this.pushed = pushed; }
    public boolean isReportedNsfw() { return reportedNsfw; }
    public void setReportedNsfw(boolean reportedNsfw) { this.reportedNsfw = reportedNsfw; }
    public String getNsfwReason() { return nsfwReason; }
    public void setNsfwReason(String nsfwReason) { this.nsfwReason = nsfwReason; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
