package com.bigid.repo;

import com.bigid.domain.UserConnection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserConnectionRepository extends JpaRepository<UserConnection, Long> {

    Optional<UserConnection> findByRequesterIdAndAddresseeId(Long requesterId, Long addresseeId);

    @Query("""
            select c from UserConnection c
            where (c.requesterId = :left and c.addresseeId = :right)
               or (c.requesterId = :right and c.addresseeId = :left)
            """)
    Optional<UserConnection> findBetween(@Param("left") Long left, @Param("right") Long right);

    List<UserConnection> findByAddresseeIdAndStatusOrderByCreatedAtDesc(Long addresseeId, String status);

    @Query("""
            select c from UserConnection c
            where c.status = 'ACCEPTED'
              and (c.requesterId = :userId or c.addresseeId = :userId)
            order by c.updatedAt desc
            """)
    List<UserConnection> findAcceptedFor(@Param("userId") Long userId);

    @Query("""
            select count(c) from UserConnection c
            where c.status = 'ACCEPTED'
              and (c.requesterId = :userId or c.addresseeId = :userId)
            """)
    long countAcceptedFor(@Param("userId") Long userId);

    void deleteByRequesterIdAndAddresseeId(Long requesterId, Long addresseeId);
}
