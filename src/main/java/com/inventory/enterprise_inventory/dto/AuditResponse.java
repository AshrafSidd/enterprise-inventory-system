/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record AuditResponse(
        Long auditId,
        Long productId,
        String sku,
        String productName,
        int systemQuantity,
        int physicalQuantity,
        int variance,
        double shrinkagePercentage,
        BigDecimal financialLoss,
        String status,
        LocalDateTime auditDate
) {}
