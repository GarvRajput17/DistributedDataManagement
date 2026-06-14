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
    public boolean reserve(Long orderId, Long productId, int quantity, Long customerId, java.math.BigDecimal amount) {
        InventoryStock stock = stockInventory.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product stock not found: " + productId));
        if (stock.getAvailableQty() < quantity) {
            outboxService.enqueueStockEvent(orderId, "STOCK_RESERVATION_FAILED", 
                String.format("{\"productId\":%d, \"quantity\":%d, \"reason\":\"Insufficient stock\", \"customerId\":%d, \"amount\":%s}", 
                productId, quantity, customerId, amount.toString()));
            return false;
        }
        stock.reserve(quantity);
        stockInventory.save(stock);
        outboxService.enqueueStockEvent(orderId, "STOCK_RESERVED", 
            String.format("{\"productId\":%d, \"quantity\":%d, \"customerId\":%d, \"amount\":%s}", 
            productId, quantity, customerId, amount.toString()));
        return true;
    }

    @Transactional
    public void release(Long orderId, Long productId, int quantity) {
        InventoryStock stock = stockInventory.findById(productId)
                .orElseThrow(() -> new IllegalArgumentException("Product stock not found: " + productId));
        stock.release(quantity);
        stockInventory.save(stock);
        outboxService.enqueueStockEvent(orderId, "STOCK_RELEASED", 
            String.format("{\"productId\":%d, \"quantity\":%d}", productId, quantity));
    }
}

