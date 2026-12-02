package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.Account;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, Long> {

    Optional<Account> findByEmailIgnoreCase(String email);

    /** Used on every request to check that an access token has not been invalidated. */
    @Query("select a.tokenVersion from Account a where a.id = :id and a.emailVerified = true")
    Optional<Integer> findTokenVersion(@Param("id") Long id);

    /** For later (invoice limit): serialises concurrent changes per account. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select a from Account a where a.id = :id")
    Optional<Account> findByIdForUpdate(@Param("id") Long id);
}