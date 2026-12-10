/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.service;

import com.inventory.enterprise_inventory.dto.AuditRequest;
import com.inventory.enterprise_inventory.dto.AuditResponse;
import com.inventory.enterprise_inventory.entity.AuditRecord;
import com.inventory.enterprise_inventory.entity.Batch;
import com.inventory.enterprise_inventory.entity.Product;
import com.inventory.enterprise_inventory.entity.StockLedger;
import com.inventory.enterprise_inventory.entity.StockLedger.MovementType;
import com.inventory.enterprise_inventory.exception.ResourceNotFoundException;
import com.inventory.enterprise_inventory.repository.AuditRecordRepository;
import com.inventory.enterprise_inventory.repository.BatchRepository;
import com.inventory.enterprise_inventory.repository.ProductRepository;
import com.inventory.enterprise_inventory.repository.StockLedgerRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final StockLedgerRepository stockLedgerRepository;
    private final AuditRecordRepository auditRecordRepository;

    public AuditService(ProductRepository productRepository,
                        BatchRepository batchRepository,
                        StockLedgerRepository stockLedgerRepository,
                        AuditRecordRepository auditRecordRepository) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.stockLedgerRepository = stockLedgerRepository;
        this.auditRecordRepository = auditRecordRepository;
    }

    @Transactional
    public AuditResponse performAudit(AuditRequest request) {
        Product product = productRepository.findById(request.productId())
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + request.productId()));

        int systemQty = batchRepository.getAvailableStockByProductId(product.getId());
        int physicalQty = request.physicalQuantity();
        int variance = physicalQty - systemQty;

        BigDecimal financialLoss = BigDecimal.ZERO;
        String auditNote = (request.note() != null && !request.note().isBlank())
                ? request.note()
                : "Cycle count reconciliation";

        if (variance < 0) {
            int missingUnits = Math.abs(variance);
            List<Batch> activeBatches = batchRepository.findAvailableBatchesFefo(product.getId());

            for (Batch batch : activeBatches) {
                if (missingUnits == 0) {
                    break;
                }
                int deduct = Math.min(batch.getQuantityRemaining(), missingUnits);
                batch.setQuantityRemaining(batch.getQuantityRemaining() - deduct);
                batchRepository.save(batch);

                BigDecimal batchLoss = batch.getCostPrice().multiply(BigDecimal.valueOf(deduct));
                financialLoss = financialLoss.add(batchLoss);

                StockLedger ledger = new StockLedger();
                ledger.setProduct(product);
                ledger.setBatch(batch);
                ledger.setMovementType(MovementType.AUDIT_LOSS);
                ledger.setQuantityChange(-deduct);
                ledger.setReferenceNote("Audit shrinkage: " + auditNote);
                stockLedgerRepository.save(ledger);

                missingUnits -= deduct;
            }
        } else if (variance > 0) {
            List<Batch> activeBatches = batchRepository.findAvailableBatchesFefo(product.getId());
            Batch targetBatch;

            if (!activeBatches.isEmpty()) {
                targetBatch = activeBatches.get(activeBatches.size() - 1);
                targetBatch.setQuantityRemaining(targetBatch.getQuantityRemaining() + variance);
            } else {
                targetBatch = new Batch();
                targetBatch.setProduct(product);
                targetBatch.setBatchNumber("ADJ-" + LocalDate.now());
                targetBatch.setQuantityRemaining(variance);
                targetBatch.setCostPrice(product.getUnitPrice());
                targetBatch.setExpiryDate(LocalDate.now().plusYears(1));
            }
            Batch savedBatch = batchRepository.save(targetBatch);

            StockLedger ledger = new StockLedger();
            ledger.setProduct(product);
            ledger.setBatch(savedBatch);
            ledger.setMovementType(MovementType.AUDIT_GAIN);
            ledger.setQuantityChange(variance);
            ledger.setReferenceNote("Audit surplus: " + auditNote);
            stockLedgerRepository.save(ledger);
        }

        AuditRecord record = new AuditRecord();
        record.setProduct(product);
        record.setSystemQuantity(systemQty);
        record.setPhysicalQuantity(physicalQty);
        record.setVariance(variance);
        record.setFinancialLoss(financialLoss.setScale(2, RoundingMode.HALF_UP));

        AuditRecord savedRecord = auditRecordRepository.save(record);
        return toResponse(savedRecord);
    }

    @Transactional(readOnly = true)
    public List<AuditResponse> getAuditHistory(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found with ID: " + productId);
        }
        return auditRecordRepository.findByProductIdOrderByAuditDateDesc(productId).stream()
                .map(this::toResponse)
                .toList();
    }

    private AuditResponse toResponse(AuditRecord record) {
        double shrinkagePct = 0.0;
        String status = "MATCHED";

        if (record.getVariance() < 0 && record.getSystemQuantity() > 0) {
            shrinkagePct = (Math.abs(record.getVariance()) * 100.0) / record.getSystemQuantity();
            shrinkagePct = Math.round(shrinkagePct * 100.0) / 100.0;
            status = "SHRINKAGE_DETECTED";
        } else if (record.getVariance() > 0) {
            status = "SURPLUS_FOUND";
        }

        return new AuditResponse(
                record.getId(),
                record.getProduct().getId(),
                record.getProduct().getSku(),
                record.getProduct().getName(),
                record.getSystemQuantity(),
                record.getPhysicalQuantity(),
                record.getVariance(),
                shrinkagePct,
                record.getFinancialLoss(),
                status,
                record.getAuditDate()
        );
    }
}
