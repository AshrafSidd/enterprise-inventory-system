/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.service;

import com.inventory.enterprise_inventory.dto.*;
import com.inventory.enterprise_inventory.entity.Batch;
import com.inventory.enterprise_inventory.entity.Product;
import com.inventory.enterprise_inventory.entity.StockLedger;
import com.inventory.enterprise_inventory.entity.StockLedger.MovementType;
import com.inventory.enterprise_inventory.exception.InsufficientStockException;
import com.inventory.enterprise_inventory.exception.ResourceNotFoundException;
import com.inventory.enterprise_inventory.repository.BatchRepository;
import com.inventory.enterprise_inventory.repository.ProductRepository;
import com.inventory.enterprise_inventory.repository.StockLedgerRepository;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InventoryService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final StockLedgerRepository stockLedgerRepository;

    public InventoryService(ProductRepository productRepository,
                            BatchRepository batchRepository,
                            StockLedgerRepository stockLedgerRepository) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.stockLedgerRepository = stockLedgerRepository;
    }

    @Transactional
    public BatchResponse receiveStock(BatchReceiveRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + request.productId()));

        if (request.expiryDate().isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Cannot receive already expired stock (Expiry: " + request.expiryDate() + ")");
        }

        String cleanBatchNum = request.batchNumber().trim().toUpperCase();
        boolean duplicateBatch = batchRepository.findByProductIdOrderByExpiryDateAsc(product.getId()).stream()
                .anyMatch(b -> b.getBatchNumber().equalsIgnoreCase(cleanBatchNum));

        if (duplicateBatch) {
            throw new IllegalArgumentException("Batch '" + cleanBatchNum + "' already exists for this product");
        }

        Batch batch = new Batch();
        batch.setProduct(product);
        batch.setBatchNumber(cleanBatchNum);
        batch.setQuantityRemaining(request.quantity());
        batch.setCostPrice(request.costPrice());
        batch.setExpiryDate(request.expiryDate());

        Batch savedBatch = batchRepository.save(batch);

        StockLedger ledger = new StockLedger();
        ledger.setProduct(product);
        ledger.setBatch(savedBatch);
        ledger.setMovementType(MovementType.PURCHASE);
        ledger.setQuantityChange(request.quantity());
        ledger.setReferenceNote("Received batch " + cleanBatchNum);
        stockLedgerRepository.save(ledger);

        return toBatchResponse(savedBatch);
    }

    @Transactional
    public StockDispatchResponse dispatchStock(StockDispatchRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + request.productId()));

        MovementType type = request.movementType() != null ? request.movementType() : MovementType.SALE;
        if (type != MovementType.SALE && type != MovementType.DAMAGED) {
            throw new IllegalArgumentException("Dispatch movementType must be SALE or DAMAGED");
        }

        List<Batch> validBatches = batchRepository.findAvailableBatchesFefo(product.getId());
        int totalAvailable = validBatches.stream().mapToInt(Batch::getQuantityRemaining).sum();

        if (totalAvailable < request.quantity()) {
            throw new InsufficientStockException(
                    "Insufficient non-expired stock for " + product.getSku()
                    + ". Requested: " + request.quantity() + ", Available: " + totalAvailable);
        }

        int remainingToDeduct = request.quantity();
        List<BatchAllocation> allocations = new ArrayList<>();

        for (Batch batch : validBatches) {
            if (remainingToDeduct == 0) {
                break;
            }

            int availableInBatch = batch.getQuantityRemaining();
            int deductFromBatch = Math.min(availableInBatch, remainingToDeduct);

            batch.setQuantityRemaining(availableInBatch - deductFromBatch);
            batchRepository.save(batch);

            StockLedger ledger = new StockLedger();
            ledger.setProduct(product);
            ledger.setBatch(batch);
            ledger.setMovementType(type);
            ledger.setQuantityChange(-deductFromBatch);
            ledger.setReferenceNote(request.referenceNote() != null ? request.referenceNote() : type.name() + " dispatch");
            stockLedgerRepository.save(ledger);

            allocations.add(new BatchAllocation(batch.getBatchNumber(), batch.getExpiryDate(), deductFromBatch));
            remainingToDeduct -= deductFromBatch;
        }

        int remainingStock = batchRepository.getAvailableStockByProductId(product.getId());
        int reorderPoint = (product.getAvgDailySales() * product.getLeadTimeDays()) + product.getSafetyStock();
        boolean lowStockAlert = remainingStock <= reorderPoint;

        return new StockDispatchResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                request.quantity(),
                remainingStock,
                lowStockAlert,
                allocations
        );
    }

    @Transactional(readOnly = true)
    public List<BatchResponse> getBatchesByProduct(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with ID: " + productId);
        }
        return batchRepository.findByProductIdOrderByExpiryDateAsc(productId).stream()
                .map(this::toBatchResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<StockLedgerResponse> getLedgerByProduct(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with ID: " + productId);
        }
        return stockLedgerRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
                .map(l -> new StockLedgerResponse(
                        l.getId(),
                        l.getProduct().getSku(),
                        l.getBatch() != null ? l.getBatch().getBatchNumber() : "N/A",
                        l.getMovementType(),
                        l.getQuantityChange(),
                        l.getReferenceNote(),
                        l.getCreatedAt()
                ))
                .toList();
    }

    private BatchResponse toBatchResponse(Batch b) {
        boolean isExpired = b.getExpiryDate().isBefore(LocalDate.now());
        return new BatchResponse(
                b.getId(),
                b.getProduct().getId(),
                b.getProduct().getSku(),
                b.getProduct().getName(),
                b.getBatchNumber(),
                b.getQuantityRemaining(),
                b.getCostPrice(),
                b.getExpiryDate(),
                isExpired
        );
    }
}
