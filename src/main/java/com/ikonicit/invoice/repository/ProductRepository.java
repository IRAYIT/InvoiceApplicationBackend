package com.ikonicit.invoice.repository;

import com.ikonicit.invoice.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {


    @Query("SELECT p FROM Product p WHERE p.isActive = true AND p.account.id = :accountId ORDER BY p.createdAt DESC")
    List<Product> findAllActiveProductsByAccountId(@Param("accountId") Long accountId);
    // Check if product code already exists
    boolean existsByProductCodeAndAccount_Id(String productCode, Long accountId);

    java.util.Optional<Product> findByIdAndAccount_IdAndIsActiveTrue(Long id, Long accountId);
}