package com.example.inventoryservice.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inventory_stock")
public class InventoryStock {
    @Id
    @Column(name = "product_id")
    private Long productId;

    @Column(name = "available_qty", nullable = false)
    private Integer availableQty;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt = Instant.now();

    protected InventoryStock() {}

    public InventoryStock(Long productId, Integer availableQty) {
        this.productId = productId;
        this.availableQty = availableQty;
    }

    public Long getProductId() {
        return productId;
    }

    public Integer getAvailableQty() {
        return availableQty;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void reserve(int quantity) {
        this.availableQty -= quantity;
        this.updatedAt = Instant.now();
    }

    public void release(int quantity) {
        this.availableQty += quantity;
        this.updatedAt = Instant.now();
    }
}

