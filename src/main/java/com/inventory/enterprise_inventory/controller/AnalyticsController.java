/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.controller;

import com.inventory.enterprise_inventory.dto.AbcClassificationResult;
import com.inventory.enterprise_inventory.dto.DashboardSummaryResponse;
import com.inventory.enterprise_inventory.service.AnalyticsService;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/dashboard")
    public DashboardSummaryResponse getDashboardSummary() {
        return analyticsService.getDashboardSummary();
    }

    @PostMapping("/recalculate-abc")
    public List<AbcClassificationResult> recalculateAbc() {
        return analyticsService.recalculateAbcClassification();
    }
}