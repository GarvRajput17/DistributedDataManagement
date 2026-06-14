package com.example.notificationservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class NotificationEventListener {
    private static final Logger log = LoggerFactory.getLogger(NotificationEventListener.class);
    private final ObjectMapper objectMapper;

    public NotificationEventListener(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = {"order-events", "payment-events", "shipment-events"}, groupId = "notification-service-group")
    public void onEvent(String message) {
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            log.info("NOTIFICATION: Processing event '{}' for Order ID: {}", type, orderId);

            switch (type) {
                case "ORDER_CREATED":
                    log.info("SENDING EMAIL: Your order #{} has been placed successfully!", orderId);
                    break;
                case "PAYMENT_CHARGED":
                    log.info("SENDING SMS: Payment for order #{} received. We are preparing your shipment.", orderId);
                    break;
                case "PAYMENT_FAILED":
                    log.warn("SENDING EMAIL: Payment for order #{} failed. Please check your bank account.", orderId);
                    break;
                case "SHIPMENT_CREATED":
                    log.info("SENDING EMAIL: Good news! Your order #{} has been shipped.", orderId);
                    break;
                case "SHIPMENT_FAILED":
                    log.error("SENDING EMAIL: We're sorry, there was an issue with shipping order #{}. A refund has been initiated.", orderId);
                    break;
            }
        } catch (Exception e) {
            log.error("Error in NotificationEventListener: {}", e.getMessage());
        }
    }
}
