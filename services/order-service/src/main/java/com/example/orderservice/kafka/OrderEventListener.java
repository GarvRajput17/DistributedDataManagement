package com.example.orderservice.kafka;

import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import com.example.orderservice.domain.Order;
import com.example.orderservice.repo.OrderDatabase;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class OrderEventListener {
    private static final Logger log = LoggerFactory.getLogger(OrderEventListener.class);
    private final OrderDatabase orderDatabase;
    private final ObjectMapper objectMapper;
    private final Map<String, com.example.orderservice.kafka.strategy.OrderEventStrategy> strategies;

    public OrderEventListener(OrderDatabase orderDatabase, 
                                ObjectMapper objectMapper,
                                Map<String, com.example.orderservice.kafka.strategy.OrderEventStrategy> strategies) {
        this.orderDatabase = orderDatabase;
        this.objectMapper = objectMapper;
        this.strategies = strategies;
    }

    @KafkaListener(topics = {"inventory-events", "payment-events", "shipment-events"}, groupId = "order-service-group")
    @Transactional
    public void onSagaEvent(String message) {
        log.info("Received SAGA event in order-service: {}", message);
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            Order order = orderDatabase.findById(orderId).orElse(null);
            if (order == null) return;

            com.example.orderservice.kafka.strategy.OrderEventStrategy strategy = strategies.get(type);
            if (strategy != null) {
                strategy.handle(order);
                orderDatabase.save(order);
            } else {
                log.warn("No strategy found for event type: {}", type);
            }
        } catch (Exception e) {
            log.error("Error processing SAGA event in order-service: {}", e.getMessage());
        }
    }
}
