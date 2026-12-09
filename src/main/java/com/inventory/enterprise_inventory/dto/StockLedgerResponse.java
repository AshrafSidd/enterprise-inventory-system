/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import com.inventory.enterprise_inventory.entity.StockLedger.MovementType;
import java.time.LocalDateTime;

/**
 *
 * @author ashraf
 */
public record StockLedgerResponse(
        Long id,
        String productSku,
        String batchNumber,
        MovementType movementType,
        int quantityChange,
        String referenceNote,
        LocalDateTime createdAt) {}
