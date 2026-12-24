package com.bigid.repo;

import com.bigid.domain.PollOption;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PollOptionRepository extends JpaRepository<PollOption, Long> {
    List<PollOption> findByPostIdOrderByIdAsc(Long postId);
    boolean existsByPostId(Long postId);
}
