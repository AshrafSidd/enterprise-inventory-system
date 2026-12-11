/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.controller;

import com.inventory.enterprise_inventory.dto.AuthUserResponse;
import com.inventory.enterprise_inventory.dto.ProfileUpdateRequest;
import com.inventory.enterprise_inventory.entity.User;
import com.inventory.enterprise_inventory.exception.ResourceNotFoundException;
import com.inventory.enterprise_inventory.repository.UserRepository;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping("/me")
    public AuthUserResponse getCurrentUser(Authentication authentication) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));
        return toResponse(user);
    }

    @PutMapping("/profile")
    public AuthUserResponse updateMyProfile(Authentication authentication,
                                            @RequestBody ProfileUpdateRequest request) {
        User user = userRepository.findByUsername(authentication.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User profile not found"));

        if (request.email() != null && !request.email().isBlank()) {
            user.setEmail(request.email().trim());
        }
        if (request.phone() != null && !request.phone().isBlank()) {
            user.setPhone(request.phone().trim());
        }
        if (request.newPassword() != null && !request.newPassword().isBlank()) {
            if (request.newPassword().length() < 6) {
                throw new IllegalArgumentException("New password must be at least 6 characters");
            }
            user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        }

        User saved = userRepository.save(user);
        return toResponse(saved);
    }

    @GetMapping("/employees")
    public List<AuthUserResponse> getAllEmployees() {
        return userRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private AuthUserResponse toResponse(User u) {
        return new AuthUserResponse(
                u.getId(),
                u.getUsername(),
                u.getRole().name(),
                u.getEmployeeCode(),
                u.getFullName(),
                u.getJobTitle(),
                u.getDepartment(),
                u.getWarehouseZone(),
                u.getEmail(),
                u.getPhone(),
                u.getShiftTiming(),
                u.getCreatedAt()
        );
    }
}