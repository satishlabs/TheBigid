package com.bigid.repo;

import com.bigid.domain.UserAccount;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {
    Optional<UserAccount> findByUsername(String username);
    Optional<UserAccount> findByEmailIgnoreCase(String email);
    boolean existsByUsername(String username);
    boolean existsByEmailIgnoreCase(String email);

    @Query("""
            select u from UserAccount u
            where u.location is not null and u.location <> ''
              and u.country is not null and u.country <> ''
            """)
    List<UserAccount> findLocatedUsers();
}
