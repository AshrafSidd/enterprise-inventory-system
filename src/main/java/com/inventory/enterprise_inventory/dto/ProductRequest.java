/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import com.inventory.enterprise_inventory.entity.Product.AbcClass;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank(message = "SKU is required") String sku,
        @NotBlank(message = "Product name is required") String name,
        String category,
        @NotNull(message = "Unit price is required") @Positive(message = "Unit price must be greater than 0") BigDecimal unitPrice,
        @Min(0) Integer avgDailySales,
        @Min(1) Integer leadTimeDays,
        @Min(0) Integer safetyStock,
        AbcClass abcClass
) {}
