package com.example.inventoryservice.service;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.example.inventoryservice.domain.InventoryStock;
import com.example.inventoryservice.repo.StockInventory;

@Service
public class InventoryApplicationService {

    private final StockInventory stockInventory;
    private final InventoryOutboxService outboxService;

    public InventoryApplicationService(StockInventory stockInventory, InventoryOutboxService outboxService) {
        this.stockInventory = stockInventory;
        this.outboxService = outboxService;
    }

    @Transactional
    public boolean reserve(Long productId, int quantity) {
        InventoryStock stock = stockInventory.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product stock not found: " + productId));
        if (stock.getAvailableQty() < quantity) {
            return false;
        }
        stock.reserve(quantity);
        stockInventory.save(stock);
        outboxService.enqueueStockEvent(productId, "STOCK_RESERVED", "reserved quantity=" + quantity);
        return true;
    }

    @Transactional
    public void release(Long productId, int quantity) {
        InventoryStock stock = stockInventory.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product stock not found: " + productId));
        stock.release(quantity);
        stockInventory.save(stock);
        outboxService.enqueueStockEvent(productId, "STOCK_RELEASED", "released quantity=" + quantity);
    }
}

