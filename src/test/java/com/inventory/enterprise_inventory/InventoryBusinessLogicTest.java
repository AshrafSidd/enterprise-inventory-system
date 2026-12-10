/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory;

import com.inventory.enterprise_inventory.dto.AuditRequest;
import com.inventory.enterprise_inventory.dto.BatchReceiveRequest;
import com.inventory.enterprise_inventory.dto.StockDispatchRequest;
import com.inventory.enterprise_inventory.entity.Batch;
import com.inventory.enterprise_inventory.entity.Product;
import com.inventory.enterprise_inventory.entity.Product.AbcClass;
import com.inventory.enterprise_inventory.entity.StockLedger.MovementType;
import com.inventory.enterprise_inventory.repository.BatchRepository;
import com.inventory.enterprise_inventory.repository.ProductRepository;
import com.inventory.enterprise_inventory.service.AnalyticsService;
import com.inventory.enterprise_inventory.service.AuditService;
import com.inventory.enterprise_inventory.service.InventoryService;
import java.math.BigDecimal;
import java.time.LocalDate;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@Transactional
class InventoryBusinessLogicTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private AuditService auditService;

    @Autowired
    private AnalyticsService analyticsService;

    @Test
    void testFefoSkipsExpiredBatchAndDeductsEarliestExpiryFirst() {
        Product product = new Product();
        product.setSku("TEST-FEFO-01");
        product.setName("Test Antibiotic");
        product.setUnitPrice(new BigDecimal("25.00"));
        product.setAvgDailySales(10);
        product.setLeadTimeDays(3);
        product.setSafetyStock(10);
        product = productRepository.save(product);

        // Insert an already-expired batch directly to verify FEFO ignores it
        Batch expiredBatch = new Batch();
        expiredBatch.setProduct(product);
        expiredBatch.setBatchNumber("EXP-OLD");
        expiredBatch.setQuantityRemaining(100);
        expiredBatch.setCostPrice(new BigDecimal("10.00"));
        expiredBatch.setExpiryDate(LocalDate.now().minusDays(5));
        batchRepository.save(expiredBatch);

        // Receive two valid batches with different expiry dates
        inventoryService.receiveStock(new BatchReceiveRequest(
                product.getId(), "VALID-SOON", 30, new BigDecimal("12.00"), LocalDate.now().plusDays(20)));
        inventoryService.receiveStock(new BatchReceiveRequest(
                product.getId(), "VALID-LATER", 50, new BigDecimal("12.50"), LocalDate.now().plusDays(120)));

        // Dispatch 40 units
        var response = inventoryService.dispatchStock(
                new StockDispatchRequest(product.getId(), 40, MovementType.SALE, "TEST-ORDER-1"));

        assertEquals(2, response.allocations().size());
        assertEquals("VALID-SOON", response.allocations().get(0).batchNumber());
        assertEquals(30, response.allocations().get(0).deductedQuantity());
        assertEquals("VALID-LATER", response.allocations().get(1).batchNumber());
        assertEquals(10, response.allocations().get(1).deductedQuantity());
        assertEquals(40, response.remainingStock());
    }

    @Test
    void testShrinkageAuditCalculatesLossUsingBatchCostPrice() {
        Product product = new Product();
        product.setSku("TEST-AUDIT-01");
        product.setName("Test Insulin Pen");
        product.setUnitPrice(new BigDecimal("50.00"));
        product = productRepository.save(product);

        inventoryService.receiveStock(new BatchReceiveRequest(
                product.getId(), "BATCH-COST-15", 20, new BigDecimal("15.00"), LocalDate.now().plusMonths(6)));

        // Physical shelf count finds 16 units instead of 20 (4 units missing)
        var audit = auditService.performAudit(
                new AuditRequest(product.getId(), 16, "JUnit cycle count"));

        assertEquals(-4, audit.variance());
        assertEquals(20.0, audit.shrinkagePercentage());
        assertEquals(new BigDecimal("60.00"), audit.financialLoss());
        assertEquals("SHRINKAGE_DETECTED", audit.status());
    }

    @Test
    void testAbcClassificationRanksHighValueItemsAsClassA() {
        Product highValue = new Product();
        highValue.setSku("TEST-ABC-HIGH");
        highValue.setName("High Revenue Medicine");
        highValue.setUnitPrice(new BigDecimal("100.00"));
        highValue.setAvgDailySales(50);
        highValue = productRepository.save(highValue);

        var rankings = analyticsService.recalculateAbcClassification();
        final Long targetId = highValue.getId();

        var topItem = rankings.stream()
                .filter(r -> r.productId().equals(targetId))
                .findFirst()
                .orElseThrow();

        assertEquals(AbcClass.A, topItem.assignedClass());
    }
}
