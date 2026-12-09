/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import com.inventory.enterprise_inventory.entity.Product.AbcClass;
import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String sku,
        String name,
        String category,
        BigDecimal unitPrice,
        int avgDailySales,
        int leadTimeDays,
        int safetyStock,
        int reorderPoint,
        int currentStock,
        boolean lowStockAlert,
        AbcClass abcClass
) {}
