/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import java.util.List;

/**
 *
 * @author ashraf
 */
public record StockDispatchResponse(
        Long productId,
        String sku,
        String productName,
        int totalDispatched,
        int remainingStock,
        boolean lowStockAlert,
        List<BatchAllocation> allocations) {}
