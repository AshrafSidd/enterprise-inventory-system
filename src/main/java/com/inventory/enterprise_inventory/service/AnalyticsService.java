/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.service;

import com.inventory.enterprise_inventory.dto.AbcBreakdown;
import com.inventory.enterprise_inventory.dto.AbcClassificationResult;
import com.inventory.enterprise_inventory.dto.DashboardSummaryResponse;
import com.inventory.enterprise_inventory.entity.Product;
import com.inventory.enterprise_inventory.entity.Product.AbcClass;
import com.inventory.enterprise_inventory.repository.AuditRecordRepository;
import com.inventory.enterprise_inventory.repository.BatchRepository;
import com.inventory.enterprise_inventory.repository.ProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AnalyticsService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final AuditRecordRepository auditRecordRepository;

    public AnalyticsService(ProductRepository productRepository,
                            BatchRepository batchRepository,
                            AuditRecordRepository auditRecordRepository) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.auditRecordRepository = auditRecordRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getDashboardSummary() {
        List<Product> products = productRepository.findAll();

        Long validUnits = batchRepository.getTotalValidStockUnits();
        long totalStockUnits = validUnits != null ? validUnits : 0L;

        BigDecimal validValue = batchRepository.getTotalValidInventoryValue();
        BigDecimal totalInventoryValue = validValue != null
                ? validValue.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal shrinkage = auditRecordRepository.getTotalShrinkageLoss();
        BigDecimal totalShrinkageLoss = shrinkage != null
                ? shrinkage.setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        int lowStockCount = 0;
        int classA = 0;
        int classB = 0;
        int classC = 0;

        for (Product p : products) {
            int reorderPoint = (p.getAvgDailySales() * p.getLeadTimeDays()) + p.getSafetyStock();
            int currentStock = batchRepository.getAvailableStockByProductId(p.getId());
            if (currentStock <= reorderPoint) {
                lowStockCount++;
            }

            if (p.getAbcClass() == AbcClass.A) {
                classA++;
            } else if (p.getAbcClass() == AbcClass.B) {
                classB++;
            } else {
                classC++;
            }
        }

        LocalDate today = LocalDate.now();
        int expiringSoonCount = batchRepository
                .findByExpiryDateBetweenAndQuantityRemainingGreaterThan(today, today.plusDays(30), 0)
                .size();

        return new DashboardSummaryResponse(
                products.size(),
                totalStockUnits,
                totalInventoryValue,
                lowStockCount,
                expiringSoonCount,
                totalShrinkageLoss,
                new AbcBreakdown(classA, classB, classC)
        );
    }

    @Transactional
    public List<AbcClassificationResult> recalculateAbcClassification() {
        List<Product> products = productRepository.findAll();
        if (products.isEmpty()) {
            return List.of();
        }

        record ProductValue(Product product, BigDecimal annualValue) {}

        List<ProductValue> ranked = products.stream()
                .map(p -> {
                    int dailySales = p.getAvgDailySales() != null ? p.getAvgDailySales() : 0;
                    BigDecimal annual = p.getUnitPrice()
                            .multiply(BigDecimal.valueOf(dailySales))
                            .multiply(BigDecimal.valueOf(365));
                    return new ProductValue(p, annual);
                })
                .sorted(Comparator.comparing(ProductValue::annualValue).reversed())
                .toList();

        BigDecimal grandTotalValue = ranked.stream()
                .map(ProductValue::annualValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal runningTotal = BigDecimal.ZERO;
        List<AbcClassificationResult> results = new ArrayList<>();

        for (ProductValue item : ranked) {
            runningTotal = runningTotal.add(item.annualValue());
            double cumulativePct = 100.0;
            AbcClass assignedClass = AbcClass.C;

            if (grandTotalValue.compareTo(BigDecimal.ZERO) > 0) {
                cumulativePct = runningTotal
                        .multiply(BigDecimal.valueOf(100))
                        .divide(grandTotalValue, 2, RoundingMode.HALF_UP)
                        .doubleValue();

                if (cumulativePct <= 80.0) {
                    assignedClass = AbcClass.A;
                } else if (cumulativePct <= 95.0) {
                    assignedClass = AbcClass.B;
                } else {
                    assignedClass = AbcClass.C;
                }
            }

            Product p = item.product();
            p.setAbcClass(assignedClass);
            productRepository.save(p);

            results.add(new AbcClassificationResult(
                    p.getId(),
                    p.getSku(),
                    p.getName(),
                    item.annualValue().setScale(2, RoundingMode.HALF_UP),
                    cumulativePct,
                    assignedClass
            ));
        }

        return results;
    }
}
