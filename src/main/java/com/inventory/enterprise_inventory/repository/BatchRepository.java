/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.inventory.enterprise_inventory.repository;

import com.inventory.enterprise_inventory.entity.Batch;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface BatchRepository extends JpaRepository<Batch, Long> {

    @Query("SELECT b FROM Batch b WHERE b.product.id = :productId " +
           "AND b.quantityRemaining > 0 AND b.expiryDate >= CURRENT_DATE " +
           "ORDER BY b.expiryDate ASC, b.receivedAt ASC")
    List<Batch> findAvailableBatchesFefo(@Param("productId") Long productId);

    @Query("SELECT COALESCE(SUM(b.quantityRemaining), 0) FROM Batch b " +
           "WHERE b.product.id = :productId AND b.quantityRemaining > 0 " +
           "AND b.expiryDate >= CURRENT_DATE")
    int getAvailableStockByProductId(@Param("productId") Long productId);

    @Query("SELECT SUM(b.quantityRemaining) FROM Batch b " +
           "WHERE b.quantityRemaining > 0 AND b.expiryDate >= CURRENT_DATE")
    Long getTotalValidStockUnits();

    @Query("SELECT SUM(b.quantityRemaining * b.costPrice) FROM Batch b " +
           "WHERE b.quantityRemaining > 0 AND b.expiryDate >= CURRENT_DATE")
    BigDecimal getTotalValidInventoryValue();

    List<Batch> findByProductIdOrderByExpiryDateAsc(Long productId);

    List<Batch> findByExpiryDateBetweenAndQuantityRemainingGreaterThan(
            LocalDate startDate, LocalDate endDate, int minQuantity);
}