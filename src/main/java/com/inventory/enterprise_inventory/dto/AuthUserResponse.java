/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Record.java to edit this template
 */
package com.inventory.enterprise_inventory.dto;

import java.time.LocalDateTime;

public record AuthUserResponse(
        Long id,
        String username,
        String role,
        String employeeCode,
        String fullName,
        String jobTitle,
        String department,
        String warehouseZone,
        String email,
        String phone,
        String shiftTiming,
        LocalDateTime createdAt
) {}