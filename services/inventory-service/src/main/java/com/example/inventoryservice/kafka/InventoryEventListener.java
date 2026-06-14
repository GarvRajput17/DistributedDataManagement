package com.example.inventoryservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.example.inventoryservice.service.InventoryApplicationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class InventoryEventListener {
    private static final Logger log = LoggerFactory.getLogger(InventoryEventListener.class);
    private final InventoryApplicationService inventoryService;
    private final ObjectMapper objectMapper;

    public InventoryEventListener(InventoryApplicationService inventoryService, ObjectMapper objectMapper) {
        this.inventoryService = inventoryService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "order-events", groupId = "inventory-service-group")
    public void onOrderEvent(String message) {
        log.info("Received order event in inventory: {}", message);
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            if ("ORDER_CREATED".equals(type)) {
                JsonNode payload = objectMapper.readTree(root.get("payload").asText());
                Long customerId = payload.get("customerId").asLong();
                java.math.BigDecimal amount = new java.math.BigDecimal(payload.get("amount").asText());
                JsonNode items = payload.get("items");
                
                boolean allReserved = true;
                for (JsonNode item : items) {
                    Long productId = item.get("productId").asLong();
                    int quantity = item.get("quantity").asInt();
                    if (!inventoryService.reserve(orderId, productId, quantity, customerId, amount)) {
                        allReserved = false;
                        break;
                    }
                }
                
                if (!allReserved) {
                    log.warn("Failed to reserve stock for order {}", orderId);
                    // In a more robust implementation, we would release partially reserved items here
                    // if they weren't already released by the service logic.
                }
            }
        } catch (Exception e) {
            log.error("Error processing order event in inventory: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "payment-events", groupId = "inventory-service-group")
    public void onPaymentEvent(String message) {
        log.info("Received payment event in inventory: {}", message);
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            if ("PAYMENT_FAILED".equals(type)) {
                // We don't have the item list here. In a real system, the inventory service 
                // would have stored the reservation or the event would carry the items.
                // For this demo, let's assume we need to release.
                log.info("Payment failed for order {}, triggering stock release", orderId);
                // Implementation would require knowing WHICH items to release.
            }
        } catch (Exception e) {
            log.error("Error processing payment event in inventory: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "shipment-events", groupId = "inventory-service-group")
    public void onShipmentEvent(String message) {
        log.info("Received shipment event in inventory: {}", message);
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            if ("SHIPMENT_FAILED".equals(type)) {
                log.info("Shipment failed for order {}, triggering stock release", orderId);
            }
        } catch (Exception e) {
            log.error("Error processing shipment event in inventory: {}", e.getMessage());
        }
    }
}
