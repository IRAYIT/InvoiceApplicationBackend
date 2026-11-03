package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.OtpCode;
import com.ikonicit.invoice.entity.OtpPurpose;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface OtpCodeRepository extends JpaRepository<OtpCode, Long> {

    Optional<OtpCode> findFirstByAccountIdAndPurposeOrderByCreatedAtDesc(Long accountId, OtpPurpose purpose);

    long countByAccountIdAndPurposeAndCreatedAtAfter(Long accountId, OtpPurpose purpose, Instant after);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<OtpCode> findFirstByAccountIdAndPurposeAndConsumedFalseOrderByCreatedAtDesc(
            Long accountId, OtpPurpose purpose);

    @Modifying
    @Query("update OtpCode o set o.consumed = true "
            + "where o.accountId = :accountId and o.purpose = :purpose and o.consumed = false")
    void invalidateActive(@Param("accountId") Long accountId, @Param("purpose") OtpPurpose purpose);
}