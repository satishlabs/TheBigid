package com.bigid.repo;

import com.bigid.domain.PostDraft;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PostDraftRepository extends JpaRepository<PostDraft, Long> {
}
