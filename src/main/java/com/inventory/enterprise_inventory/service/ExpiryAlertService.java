/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.service;

import com.inventory.enterprise_inventory.dto.ExpiringBatchAlert;
import com.inventory.enterprise_inventory.entity.Batch;
import com.inventory.enterprise_inventory.repository.BatchRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ExpiryAlertService {

    private static final Logger log = LoggerFactory.getLogger(ExpiryAlertService.class);
    private final BatchRepository batchRepository;

    public ExpiryAlertService(BatchRepository batchRepository) {
        this.batchRepository = batchRepository;
    }

    @Transactional(readOnly = true)
    public List<ExpiringBatchAlert> getExpiringBatches(int daysAhead) {
        LocalDate today = LocalDate.now();
        LocalDate cutoff = today.plusDays(daysAhead);

        List<Batch> batches = batchRepository
                .findByExpiryDateBetweenAndQuantityRemainingGreaterThan(today, cutoff, 0);

        return batches.stream()
                .map(b -> {
                    long daysLeft = ChronoUnit.DAYS.between(today, b.getExpiryDate());
                    BigDecimal riskValue = b.getCostPrice()
                            .multiply(BigDecimal.valueOf(b.getQuantityRemaining()));

                    return new ExpiringBatchAlert(
                            b.getId(),
                            b.getProduct().getSku(),
                            b.getProduct().getName(),
                            b.getBatchNumber(),
                            b.getQuantityRemaining(),
                            b.getExpiryDate(),
                            daysLeft,
                            riskValue
                    );
                })
                .toList();
    }

    @Scheduled(cron = "0 0 8 * * *")
    public void runDailyExpiryScan() {
        List<ExpiringBatchAlert> alerts = getExpiringBatches(30);
        if (alerts.isEmpty()) {
            log.info("[EXPIRY SCAN] No batches expiring within the next 30 days.");
            return;
        }

        BigDecimal totalAtRisk = alerts.stream()
                .map(ExpiringBatchAlert::atRiskValue)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        log.warn("[EXPIRY SCAN ALERT] {} batch(es) expiring within 30 days. Total stock value at risk: {}",
                alerts.size(), totalAtRisk);
    }
}
