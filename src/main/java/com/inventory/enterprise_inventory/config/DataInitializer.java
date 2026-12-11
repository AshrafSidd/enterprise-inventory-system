/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.config;

import com.inventory.enterprise_inventory.dto.AuditRequest;
import com.inventory.enterprise_inventory.dto.BatchReceiveRequest;
import com.inventory.enterprise_inventory.dto.ProductRequest;
import com.inventory.enterprise_inventory.dto.ProductResponse;
import com.inventory.enterprise_inventory.dto.StockDispatchRequest;
import com.inventory.enterprise_inventory.entity.Product.AbcClass;
import com.inventory.enterprise_inventory.entity.StockLedger.MovementType;
import com.inventory.enterprise_inventory.entity.User;
import com.inventory.enterprise_inventory.entity.User.Role;
import com.inventory.enterprise_inventory.repository.ProductRepository;
import com.inventory.enterprise_inventory.repository.UserRepository;
import com.inventory.enterprise_inventory.service.AnalyticsService;
import com.inventory.enterprise_inventory.service.AuditService;
import com.inventory.enterprise_inventory.service.InventoryService;
import com.inventory.enterprise_inventory.service.ProductService;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProductService productService;
    private final InventoryService inventoryService;
    private final AuditService auditService;
    private final AnalyticsService analyticsService;

    public DataInitializer(UserRepository userRepository,
                           ProductRepository productRepository,
                           PasswordEncoder passwordEncoder,
                           ProductService productService,
                           InventoryService inventoryService,
                           AuditService auditService,
                           AnalyticsService analyticsService) {
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.passwordEncoder = passwordEncoder;
        this.productService = productService;
        this.inventoryService = inventoryService;
        this.auditService = auditService;
        this.analyticsService = analyticsService;
    }

    @Override
    public void run(String... args) {
        if (userRepository.count() == 0) {
            createUser("staff", "staff123", Role.WAREHOUSE_STAFF,
                    "EMP-1042", "Tariq Al-Mansoor", "Warehouse Shift Lead",
                    "Logistics & Dispatch", "Cold-Chain Bay B",
                    "tariq.m@invguard.local", "+91-98390-11042", "Morning (08:00 - 16:00)");

            createUser("analyst", "analyst123", Role.INVENTORY_ANALYST,
                    "EMP-1018", "Sana Siddiqui", "Senior Inventory Analyst",
                    "Supply Chain Control", "Central Audit Desk",
                    "sana.s@invguard.local", "+91-98390-11018", "General (09:30 - 17:30)");

            createUser("admin", "admin123", Role.ADMIN,
                    "EMP-1001", "Ashraf Siddiqui", "Supply Chain Systems Admin",
                    "Operations & IT", "Main Headquarters",
                    "ashrafsiddiqui125@gmail.com", "+91-86049-39621", "Flexible / Admin");
        }

        if (productRepository.count() == 0) {
            seedDemoInventory();
        }
    }

    private void createUser(String username, String rawPassword, Role role,
                            String empCode, String fullName, String jobTitle,
                            String department, String zone, String email,
                            String phone, String shift) {
        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role);
        user.setEmployeeCode(empCode);
        user.setFullName(fullName);
        user.setJobTitle(jobTitle);
        user.setDepartment(department);
        user.setWarehouseZone(zone);
        user.setEmail(email);
        user.setPhone(phone);
        user.setShiftTiming(shift);
        userRepository.save(user);
    }

    private void seedDemoInventory() {
        LocalDate today = LocalDate.now();

        // 1. High-Value Cold Chain Item (Class A + Near-Expiry + Low Stock after Audit)
        ProductResponse insulin = productService.createProduct(new ProductRequest(
                "MED-INS-100", "Insulin Glargine 100IU Pen", "Diabetes Care",
                new BigDecimal("65.00"), 12, 5, 25, AbcClass.A));
        inventoryService.receiveStock(new BatchReceiveRequest(
                insulin.id(), "INS-26DEC", 20, new BigDecimal("42.00"), today.plusDays(14)));
        inventoryService.receiveStock(new BatchReceiveRequest(
                insulin.id(), "INS-27JUN", 80, new BigDecimal("43.50"), today.plusDays(180)));
        inventoryService.dispatchStock(new StockDispatchRequest(
                insulin.id(), 15, MovementType.SALE, "INV-4012"));
        auditService.performAudit(new AuditRequest(
                insulin.id(), 82, "Cold-storage cycle count (3 pens damaged)"));

        // 2. Fast-Moving Antibiotic (Class A + Near-Expiry Watchlist)
        ProductResponse augmentin = productService.createProduct(new ProductRequest(
                "MED-AUG-625", "Augmentin 625mg Tablets", "Antibiotics",
                new BigDecimal("42.00"), 18, 4, 30, AbcClass.A));
        inventoryService.receiveStock(new BatchReceiveRequest(
                augmentin.id(), "AUG-27JAN", 60, new BigDecimal("26.00"), today.plusDays(22)));
        inventoryService.receiveStock(new BatchReceiveRequest(
                augmentin.id(), "AUG-27SEP", 140, new BigDecimal("26.50"), today.plusDays(260)));
        inventoryService.dispatchStock(new StockDispatchRequest(
                augmentin.id(), 45, MovementType.SALE, "INV-4018"));

        // 3. Core Analgesic (Class A + Healthy Stock)
        ProductResponse panadol = productService.createProduct(new ProductRequest(
                "MED-PAN-500", "Panadol Extra 500mg", "Analgesics",
                new BigDecimal("18.50"), 25, 3, 40, AbcClass.A));
        inventoryService.receiveStock(new BatchReceiveRequest(
                panadol.id(), "PAN-27MAR", 90, new BigDecimal("11.00"), today.plusDays(95)));
        inventoryService.receiveStock(new BatchReceiveRequest(
                panadol.id(), "PAN-27NOV", 150, new BigDecimal("11.20"), today.plusDays(330)));
        inventoryService.dispatchStock(new StockDispatchRequest(
                panadol.id(), 60, MovementType.SALE, "INV-4021"));

        // 4. Cardiovascular Care (Class B + Low Stock Alert)
        ProductResponse atorvastatin = productService.createProduct(new ProductRequest(
                "MED-ATV-20", "Atorvastatin 20mg Tablets", "Cardiovascular",
                new BigDecimal("28.00"), 8, 5, 20, AbcClass.B));
        inventoryService.receiveStock(new BatchReceiveRequest(
                atorvastatin.id(), "ATV-27APR", 55, new BigDecimal("16.50"), today.plusDays(130)));
        inventoryService.dispatchStock(new StockDispatchRequest(
                atorvastatin.id(), 10, MovementType.SALE, "INV-4025"));

        // 5. Gastroenterology (Class B + Shrinkage Audit History)
        ProductResponse omeprazole = productService.createProduct(new ProductRequest(
                "MED-OMZ-20", "Omeprazole 20mg Capsules", "Gastroenterology",
                new BigDecimal("22.00"), 7, 4, 15, AbcClass.B));
        inventoryService.receiveStock(new BatchReceiveRequest(
                omeprazole.id(), "OMZ-27MAY", 110, new BigDecimal("12.00"), today.plusDays(160)));
        auditService.performAudit(new AuditRequest(
                omeprazole.id(), 106, "Monthly shelf reconciliation"));

        // 6. Antihistamine (Class C + Near-Expiry Batch)
        ProductResponse cetirizine = productService.createProduct(new ProductRequest(
                "MED-CET-10", "Cetirizine 10mg Box", "Antihistamines",
                new BigDecimal("12.50"), 6, 3, 15, AbcClass.C));
        inventoryService.receiveStock(new BatchReceiveRequest(
                cetirizine.id(), "CET-27JAN", 25, new BigDecimal("6.50"), today.plusDays(19)));
        inventoryService.receiveStock(new BatchReceiveRequest(
                cetirizine.id(), "CET-27AUG", 90, new BigDecimal("6.80"), today.plusDays(240)));

        // 7. Surgical Consumable (Class C + Damaged Write-off Ledger Entry)
        ProductResponse syringe = productService.createProduct(new ProductRequest(
                "SUP-SYR-5ML", "Disposable Syringe 5ml (Box)", "Surgical Supplies",
                new BigDecimal("1.50"), 30, 2, 50, AbcClass.C));
        inventoryService.receiveStock(new BatchReceiveRequest(
                syringe.id(), "SYR-28JAN", 300, new BigDecimal("0.75"), today.plusDays(400)));
        inventoryService.dispatchStock(new StockDispatchRequest(
                syringe.id(), 12, MovementType.DAMAGED, "Damaged outer carton on arrival"));

        // 8. Examination Gloves (Class C + Healthy Stock)
        ProductResponse gloves = productService.createProduct(new ProductRequest(
                "SUP-GLV-M", "Nitrile Examination Gloves (M)", "Surgical Supplies",
                new BigDecimal("14.00"), 3, 4, 10, AbcClass.C));
        inventoryService.receiveStock(new BatchReceiveRequest(
                gloves.id(), "GLV-27OCT", 40, new BigDecimal("8.50"), today.plusDays(300)));

        // Run Pareto ABC Classification across all 8 products
        analyticsService.recalculateAbcClassification();
    }
}