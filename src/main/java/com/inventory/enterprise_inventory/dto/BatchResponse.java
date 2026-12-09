/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 *
 * @author ashraf
 */
public record BatchResponse(
        Long id,
        Long productId,
        String productSku,
        String productName,
        String batchNumber,
        int quantityRemaining,
        BigDecimal costPrice,
        LocalDate expiryDate,
        boolean expired) {

}
