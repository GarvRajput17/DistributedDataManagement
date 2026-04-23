package com.example.inventoryservice.domain;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "inventory_idempotency_records")
public class InventoryIdempotencyRecord {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 200)
    private String idempotencyKey;

    @Column(name = "success", nullable = false)
    private boolean success;

    @Column(name = "message", length = 500)
    private String message;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected InventoryIdempotencyRecord() {}

    public InventoryIdempotencyRecord(String idempotencyKey, boolean success, String message) {
        this.idempotencyKey = idempotencyKey;
        this.success = success;
        this.message = message;
    }

    public String getIdempotencyKey() {
        return idempotencyKey;
    }

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }
}

