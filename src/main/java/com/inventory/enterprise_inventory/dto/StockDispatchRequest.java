/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import com.inventory.enterprise_inventory.entity.StockLedger.MovementType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

/**
 *
 * @author ashraf
 */
public record StockDispatchRequest(
        @NotNull(message = "Product ID is required") Long productId,
        @NotNull(message = "Quantity is required") @Positive(message = "Quantity must be greater than 0") Integer quantity,
        MovementType movementType,
        String referenceNote) {

}
