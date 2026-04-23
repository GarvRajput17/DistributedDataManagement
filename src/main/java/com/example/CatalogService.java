package com.example;

import java.util.List;

import org.springframework.stereotype.Service;

/**
 * Business logic layer for catalog operations.
 */
@Service
public class CatalogService {

    private final CatalogDatabase catalogDatabase;
    private final ProductDatabase productDatabase;

    public CatalogService(CatalogDatabase catalogDatabase, ProductDatabase productDatabase) {
        this.catalogDatabase = catalogDatabase;
        this.productDatabase = productDatabase;
    }

    public List<ProductStockDto> getAllProductsWithStock() {
        return catalogDatabase.findAllProductsWithStock();
    }

    public List<Product> getAllActiveProducts() {
        return productDatabase.findByActiveTrue();
    }
}