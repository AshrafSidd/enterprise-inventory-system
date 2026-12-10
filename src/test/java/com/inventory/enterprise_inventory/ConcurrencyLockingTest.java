/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory;

import com.inventory.enterprise_inventory.dto.BatchReceiveRequest;
import com.inventory.enterprise_inventory.dto.StockDispatchRequest;
import com.inventory.enterprise_inventory.entity.Product;
import com.inventory.enterprise_inventory.entity.StockLedger.MovementType;
import com.inventory.enterprise_inventory.repository.BatchRepository;
import com.inventory.enterprise_inventory.repository.ProductRepository;
import com.inventory.enterprise_inventory.repository.StockLedgerRepository;
import com.inventory.enterprise_inventory.service.InventoryService;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest
class ConcurrencyLockingTest {

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private BatchRepository batchRepository;

    @Autowired
    private StockLedgerRepository stockLedgerRepository;

    @Autowired
    private InventoryService inventoryService;

    private Long createdProductId;

    @AfterEach
    void cleanUpTestData() {
        if (createdProductId != null) {
            stockLedgerRepository.deleteAll(stockLedgerRepository.findByProductIdOrderByCreatedAtDesc(createdProductId));
            batchRepository.deleteAll(batchRepository.findByProductIdOrderByExpiryDateAsc(createdProductId));
            productRepository.deleteById(createdProductId);
        }
    }

    @Test
    void testOptimisticLockingPreventsOversellingOnSimultaneousOrders() throws InterruptedException {
        Product product = new Product();
        product.setSku("TEST-LOCK-99");
        product.setName("Limited Stock Vaccine");
        product.setUnitPrice(new BigDecimal("80.00"));
        product = productRepository.save(product);
        createdProductId = product.getId();

        // Only 10 units available in stock
        inventoryService.receiveStock(new BatchReceiveRequest(
                createdProductId, "BATCH-SINGLE-10", 10, new BigDecimal("40.00"), LocalDate.now().plusMonths(4)));

        CountDownLatch readyLatch = new CountDownLatch(2);
        CountDownLatch startSignal = new CountDownLatch(1);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger rejectedCount = new AtomicInteger(0);

        ExecutorService executor = Executors.newFixedThreadPool(2);

        for (int i = 1; i <= 2; i++) {
            final int orderNum = i;
            executor.submit(() -> {
                try {
                    readyLatch.countDown();
                    startSignal.await();
                    inventoryService.dispatchStock(new StockDispatchRequest(
                            createdProductId, 10, MovementType.SALE, "SIMULTANEOUS-ORDER-" + orderNum));
                    successCount.incrementAndGet();
                } catch (Exception ex) {
                    rejectedCount.incrementAndGet();
                }
            });
        }

        // Wait until both threads are ready, then fire them at the exact same instant
        readyLatch.await();
        startSignal.countDown();
        executor.shutdown();
        executor.awaitTermination(10, TimeUnit.SECONDS);

        int finalStock = batchRepository.getAvailableStockByProductId(createdProductId);

        assertEquals(1, successCount.get(), "Exactly one concurrent order should succeed");
        assertEquals(1, rejectedCount.get(), "Second simultaneous order must be blocked");
        assertEquals(0, finalStock, "Stock must never drop below zero");
    }
}
