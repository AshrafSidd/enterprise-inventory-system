/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import com.inventory.enterprise_inventory.entity.Product.AbcClass;
import java.math.BigDecimal;

public record AbcClassificationResult(
        Long productId,
        String sku,
        String name,
        BigDecimal annualConsumptionValue,
        double cumulativePercentage,
        AbcClass assignedClass
) {}