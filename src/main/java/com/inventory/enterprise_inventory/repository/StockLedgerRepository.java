/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.inventory.enterprise_inventory.repository;

import com.inventory.enterprise_inventory.entity.StockLedger;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 *
 * @author ashraf
 */
public interface StockLedgerRepository extends JpaRepository<StockLedger, Long>{
    List<StockLedger> findByProductIdOrderByCreatedAtDesc(Long productId);
    
}
