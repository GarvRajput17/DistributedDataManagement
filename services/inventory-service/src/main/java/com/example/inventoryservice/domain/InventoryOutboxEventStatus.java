package com.example.inventoryservice.domain;

public enum InventoryOutboxEventStatus {
    PENDING,
    IN_PROGRESS,
    FAILED,
    PUBLISHED
}

