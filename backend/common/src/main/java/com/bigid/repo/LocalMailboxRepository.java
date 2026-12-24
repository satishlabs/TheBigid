package com.bigid.repo;

import com.bigid.domain.LocalMailbox;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LocalMailboxRepository extends JpaRepository<LocalMailbox, Long> {
    List<LocalMailbox> findTop20ByOrderByCreatedAtDesc();
}
