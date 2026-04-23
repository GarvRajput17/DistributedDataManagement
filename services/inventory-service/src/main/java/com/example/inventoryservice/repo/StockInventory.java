package com.example.inventoryservice.repo;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.inventoryservice.domain.InventoryStock;

public interface StockInventory extends JpaRepository<InventoryStock, Long> {
}
