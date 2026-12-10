/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import java.math.BigDecimal;

public record DashboardSummaryResponse(
        long totalProducts,
        long totalStockUnits,
        BigDecimal totalInventoryValue,
        int lowStockProducts,
        int expiringSoonBatches,
        BigDecimal totalShrinkageLoss,
        AbcBreakdown abcBreakdown
) {}
