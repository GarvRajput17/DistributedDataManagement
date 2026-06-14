package com.example.shipmentservice.kafka;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import com.example.shipmentservice.service.ShipmentApplicationService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

@Component
public class ShipmentEventListener {
    private static final Logger log = LoggerFactory.getLogger(ShipmentEventListener.class);
    private final ShipmentApplicationService shipmentService;
    private final ObjectMapper objectMapper;

    public ShipmentEventListener(ShipmentApplicationService shipmentService, ObjectMapper objectMapper) {
        this.shipmentService = shipmentService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(topics = "payment-events", groupId = "shipment-service-group")
    public void onPaymentEvent(String message) {
        log.info("Received payment event in shipment: {}", message);
        try {
            JsonNode root = objectMapper.readTree(message);
            Long orderId = root.get("orderId").asLong();
            String type = root.get("type").asText();
            
            if ("PAYMENT_CHARGED".equals(type)) {
                // In choreography, we need customerId to handle potential future refunds 
                // if shipment fails later in this same service.
                JsonNode payload = objectMapper.readTree(root.get("payload").asText());
                Long customerId = payload.get("customerId").asLong();
                shipmentService.createShipment(orderId, customerId);
            }
        } catch (Exception e) {
            log.error("Error processing payment event in shipment: {}", e.getMessage());
        }
    }
}
