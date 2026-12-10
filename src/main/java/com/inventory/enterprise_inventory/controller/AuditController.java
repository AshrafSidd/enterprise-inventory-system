/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.controller;

import com.inventory.enterprise_inventory.dto.AuditRequest;
import com.inventory.enterprise_inventory.dto.AuditResponse;
import com.inventory.enterprise_inventory.service.AuditService;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/audits")
public class AuditController {

    private final AuditService auditService;

    public AuditController(AuditService auditService) {
        this.auditService = auditService;
    }

    @PostMapping
    public ResponseEntity<AuditResponse> runAudit(@Valid @RequestBody AuditRequest request) {
        AuditResponse result = auditService.performAudit(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(result);
    }

    @GetMapping("/products/{productId}")
    public List<AuditResponse> getProductAudits(@PathVariable Long productId) {
        return auditService.getAuditHistory(productId);
    }
}
