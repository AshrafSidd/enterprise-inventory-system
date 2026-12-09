/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import java.time.LocalDate;

/**
 *
 * @author ashraf
 */
public record BatchAllocation(
        String batchNumber,
        LocalDate expiryDate,
        int deductedQuantity) {}
