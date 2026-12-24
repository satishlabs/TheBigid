package com.bigid.repo;

import com.bigid.domain.DirectMessage;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DirectMessageRepository extends JpaRepository<DirectMessage, Long> {

    List<DirectMessage> findByConversationIdOrderByCreatedAtAsc(Long conversationId);

    Optional<DirectMessage> findFirstByConversationIdOrderByCreatedAtDesc(Long conversationId);

    long countByConversationIdAndSenderIdNotAndReadAtIsNull(Long conversationId, Long senderId);

    @Query("""
            select count(m) from DirectMessage m
            join Conversation c on c.id = m.conversationId
            where (c.userLowId = :userId or c.userHighId = :userId)
              and m.senderId <> :userId
              and m.readAt is null
            """)
    long countUnreadFor(@Param("userId") Long userId);

    @Modifying
    @Query("""
            update DirectMessage m
            set m.readAt = CURRENT_TIMESTAMP
            where m.conversationId = :conversationId
              and m.senderId <> :userId
              and m.readAt is null
            """)
    int markRead(@Param("conversationId") Long conversationId, @Param("userId") Long userId);
}
