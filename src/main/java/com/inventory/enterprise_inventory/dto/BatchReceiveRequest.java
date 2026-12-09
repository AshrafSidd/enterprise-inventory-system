/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 *
 * @author ashraf
 */
public record BatchReceiveRequest(
        @NotNull(message = "Product ID is required") Long productId,
        @NotBlank(message = "Batch number is required") String batchNumber,
        @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be greater than 0") Integer quantity,
        @NotNull(message = "Cost price is required") @Positive(message = "Cost price must be greater than 0") BigDecimal costPrice,
        @NotNull(message = "Expiry date is required") LocalDate expiryDate
) {}
