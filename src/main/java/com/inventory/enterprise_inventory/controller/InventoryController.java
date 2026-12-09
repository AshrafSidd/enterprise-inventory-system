/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.controller;

import com.inventory.enterprise_inventory.dto.*;
import com.inventory.enterprise_inventory.service.InventoryService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    private final InventoryService inventoryService;

    public InventoryController(InventoryService inventoryService) {
        this.inventoryService = inventoryService;
    }

    @PostMapping("/receive")
    public ResponseEntity<BatchResponse> receiveStock(@Valid @RequestBody BatchReceiveRequest request) {
        BatchResponse batch = inventoryService.receiveStock(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(batch);
    }

    @PostMapping("/dispatch")
    public ResponseEntity<StockDispatchResponse> dispatchStock(@Valid @RequestBody StockDispatchRequest request) {
        return ResponseEntity.ok(inventoryService.dispatchStock(request));
    }

    @GetMapping("/products/{productId}/batches")
    public List<BatchResponse> getProductBatches(@PathVariable Long productId) {
        return inventoryService.getBatchesByProduct(productId);
    }

    @GetMapping("/products/{productId}/ledger")
    public List<StockLedgerResponse> getProductLedger(@PathVariable Long productId) {
        return inventoryService.getLedgerByProduct(productId);
    }
}