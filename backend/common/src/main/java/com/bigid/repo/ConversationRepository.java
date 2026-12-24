package com.bigid.repo;

import com.bigid.domain.Conversation;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    Optional<Conversation> findByUserLowIdAndUserHighId(Long userLowId, Long userHighId);

    @Query("""
            select c from Conversation c
            where c.userLowId = :userId or c.userHighId = :userId
            order by c.updatedAt desc
            """)
    List<Conversation> findForUser(@Param("userId") Long userId);
}
