/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.inventory.enterprise_inventory.service;

import com.inventory.enterprise_inventory.dto.ProductRequest;
import com.inventory.enterprise_inventory.dto.ProductResponse;
import com.inventory.enterprise_inventory.entity.Product;
import com.inventory.enterprise_inventory.entity.Product.AbcClass;
import com.inventory.enterprise_inventory.exception.ResourceNotFoundException;
import com.inventory.enterprise_inventory.repository.BatchRepository;
import com.inventory.enterprise_inventory.repository.ProductRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;

    public ProductService(ProductRepository productRepository, BatchRepository batchRepository) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
    }

    @Transactional
    public ProductResponse createProduct(ProductRequest request) {
        if (productRepository.existsBySku(request.sku().trim())) {
            throw new IllegalArgumentException("Product with SKU '" + request.sku() + "' already exists");
        }

        Product product = new Product();
        product.setSku(request.sku().trim().toUpperCase());
        product.setName(request.name().trim());
        product.setCategory(request.category());
        product.setUnitPrice(request.unitPrice());
        product.setAvgDailySales(request.avgDailySales() != null ? request.avgDailySales() : 0);
        product.setLeadTimeDays(request.leadTimeDays() != null ? request.leadTimeDays() : 3);
        product.setSafetyStock(request.safetyStock() != null ? request.safetyStock() : 10);
        product.setAbcClass(request.abcClass() != null ? request.abcClass() : AbcClass.C);

        Product saved = productRepository.save(product);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getAllProducts() {
        return productRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductById(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with ID: " + id));
        return toResponse(product);
    }

    private ProductResponse toResponse(Product p) {
        int avgSales = p.getAvgDailySales() != null ? p.getAvgDailySales() : 0;
        int leadTime = p.getLeadTimeDays() != null ? p.getLeadTimeDays() : 3;
        int safety = p.getSafetyStock() != null ? p.getSafetyStock() : 10;

        int reorderPoint = (avgSales * leadTime) + safety;
        int currentStock = batchRepository.getAvailableStockByProductId(p.getId());
        boolean lowStockAlert = currentStock <= reorderPoint;

        return new ProductResponse(
                p.getId(),
                p.getSku(),
                p.getName(),
                p.getCategory(),
                p.getUnitPrice(),
                avgSales,
                leadTime,
                safety,
                reorderPoint,
                currentStock,
                lowStockAlert,
                p.getAbcClass()
        );
    }
}
