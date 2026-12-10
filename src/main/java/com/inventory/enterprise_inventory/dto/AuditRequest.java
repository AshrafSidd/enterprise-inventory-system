/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;


public record AuditRequest(
        @NotNull(message = "Product ID is required") Long productId,
        @NotNull(message = "Physical quantity is required") @Min(value = 0, message = "Physical quantity cannot be negative") Integer physicalQuantity, String note
        ) {}
