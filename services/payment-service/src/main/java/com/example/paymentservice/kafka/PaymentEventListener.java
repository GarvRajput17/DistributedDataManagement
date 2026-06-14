package com.example.paymentservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.example.paymentservice.service.PaymentApplicationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class PaymentEventListener {
    private static final Logger log = LoggerFactory.getLogger(PaymentEventListener.class);
    private final PaymentApplicationService paymentService;
    private final ObjectMapper objectMapper;

    public PaymentEventListener(PaymentApplicationService paymentService, ObjectMapper objectMapper) {
        this.paymentService = paymentService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "inventory-events", groupId = "payment-service-group")
    public void onInventoryEvent(String message) {
        log.info("Received inventory event in payment: {}", message);
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            if ("STOCK_RESERVED".equals(type)) {
                JsonNode payload = root.get("payload");
                Long customerId = payload.get("customerId").asLong();
                java.math.BigDecimal amount = new java.math.BigDecimal(payload.get("amount").asText());
                
                String idempotencyKey = "pay-charge-" + orderId;
                paymentService.charge(orderId, amount, customerId, idempotencyKey);
            }
        } catch (Exception e) {
            log.error("Error processing inventory event in payment: {}", e.getMessage());
        }
    }

    @KafkaListener(topics = "shipment-events", groupId = "payment-service-group")
    public void onShipmentEvent(String message) {
        log.info("Received shipment event in payment: {}", message);
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            if ("SHIPMENT_FAILED".equals(type)) {
                // In choreography, the shipment-events message for SHIPMENT_FAILED 
                // should probably include customerId if we need it for refund.
                // For now, let's assume we retrieve it or it's in the payload.
                JsonNode payload = root.get("payload");
                if (payload.has("customerId")) {
                    Long customerId = payload.get("customerId").asLong();
                    String idempotencyKey = "pay-refund-" + orderId;
                    paymentService.refund(orderId, customerId, idempotencyKey);
                }
            }
        } catch (Exception e) {
            log.error("Error processing shipment event in payment: {}", e.getMessage());
        }
    }
}
