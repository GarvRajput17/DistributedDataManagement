package com.example.inventoryservice.repo;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.inventoryservice.domain.InventoryIdempotencyRecord;

public interface InventoryIdempotencyRepository extends JpaRepository<InventoryIdempotencyRecord, Long> {
    Optional<InventoryIdempotencyRecord> findByIdempotencyKey(String idempotencyKey);
}

