package com.example;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * HTTP API for catalog.
 */
@RestController
public class CatalogController {

    private final CatalogService catalogService;

    public CatalogController(CatalogService catalogService) {
        this.catalogService = catalogService;
    }

    // GET /products
    @GetMapping("/products")
    public List<ProductStockDto> getProducts() {
        return catalogService.getAllProductsWithStock();
    }

    // GET /products/active
    @GetMapping("/products/active")
    public List<Product> getActiveProducts() {
        return catalogService.getAllActiveProducts();
    }
}