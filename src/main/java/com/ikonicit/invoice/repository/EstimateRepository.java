package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.Estimate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface EstimateRepository extends JpaRepository<Estimate, Long> {

    // Get all active estimates
    @Query("SELECT e FROM Estimate e WHERE e.active = true AND e.client.account.id = :accountId ORDER BY e.createdAt DESC")
    List<Estimate> findAllActiveEstimatesByAccountId(@Param("accountId") Long accountId);

    // Auto-generate estimate number
    @Query("SELECT COUNT(e) FROM Estimate e")
    Long countAllEstimates();

    List<Estimate> findByClient_IdAndClient_Account_IdAndActiveTrue(Long clientId, Long accountId);

    Optional<Estimate> findByIdAndClient_Account_IdAndActiveTrue(Long id, Long accountId);
}