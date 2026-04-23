package com.example;

import java.util.Optional;

import org.springframework.data.jpa.Database.JpaDatabase;

public interface stockInventory extends JpaDatabase<InventoryStock, Long> {

    Optional<InventoryStock> findByProductId(Long productId);
}

