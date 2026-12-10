/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.controller;

import com.inventory.enterprise_inventory.dto.ExpiringBatchAlert;
import com.inventory.enterprise_inventory.service.ExpiryAlertService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/alerts")
public class AlertController {

    private final ExpiryAlertService expiryAlertService;

    public AlertController(ExpiryAlertService expiryAlertService) {
        this.expiryAlertService = expiryAlertService;
    }

    @GetMapping("/expiring")
    public List<ExpiringBatchAlert> getExpiringStock(@RequestParam(defaultValue = "30") int days) {
        return expiryAlertService.getExpiringBatches(days);
    }
}
