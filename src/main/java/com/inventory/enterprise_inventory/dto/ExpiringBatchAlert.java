/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpiringBatchAlert(
        Long batchId,
        String sku,
        String productName,
        String batchNumber,
        int quantityRemaining,
        LocalDate expiryDate,
        long daysUntilExpiry,
        BigDecimal atRiskValue
) {}
